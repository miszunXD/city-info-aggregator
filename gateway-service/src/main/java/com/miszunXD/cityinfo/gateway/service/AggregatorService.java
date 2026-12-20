package com.miszunXD.cityinfo.gateway.service;

import com.miszunXD.cityinfo.gateway.client.CityServiceClient;
import com.miszunXD.cityinfo.gateway.client.InfoServiceClient;
import com.miszunXD.cityinfo.gateway.client.WeatherServiceClient;
import com.miszunXD.cityinfo.gateway.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

@Service
@RequiredArgsConstructor
@Slf4j
public class AggregatorService {

    private final CityServiceClient cityServiceClient;
    private final InfoServiceClient infoServiceClient;
    private final WeatherServiceClient weatherServiceClient;
    private final ExecutorService aggregatorExecutor;
    private final CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public CityAggregateResponse aggregate(String city, String lang, String units) {
        log.info("Aggregating city: {}, lang: {}, units: {}", city, lang, units);
        Instant requestedAt = Instant.now();

        CityDto cityDto = cityServiceClient.getCity(city, lang);

        CompletableFuture<Optional<WeatherDto>> weatherFuture = CompletableFuture.supplyAsync(
                () -> fetchWeather(cityDto, units), aggregatorExecutor);

        CompletableFuture<Optional<InfoResponse>> infoFuture = CompletableFuture.supplyAsync(
                () -> fetchInfo(cityDto, lang), aggregatorExecutor);

        Optional<WeatherDto> weather = weatherFuture.join();
        Optional<InfoResponse> info = infoFuture.join();

        List<String> warnings = new ArrayList<>();
        if (weather.isEmpty()) {
            warnings.add("weather-service unavailable");
        }
        if (info.isEmpty()) {
            warnings.add("info-service unavailable");
        }

        Meta meta = new Meta(requestedAt, collectSources(weather, info), !warnings.isEmpty(), warnings);

        return new CityAggregateResponse(
                cityDto,
                weather.orElse(null),
                info.map(InfoResponse::info).orElse(null),
                info.map(InfoResponse::fx).orElse(null),
                meta
        );
    }

    private Optional<InfoResponse> fetchInfo(CityDto city, String lang) {
        return circuitBreakerFactory.create("info").run(
                () -> Optional.of(infoServiceClient.getInfo(city.lat(), city.lon(), lang, city.country())),
                throwable -> {
                    log.warn("info-service unavailable: {}", throwable.toString());
                    return Optional.empty();
                });
    }

    private Optional<WeatherDto> fetchWeather(CityDto city, String units) {
        return circuitBreakerFactory.create("weather").run(
                () -> Optional.of(weatherServiceClient.getWeather(city.lat(), city.lon(), units)),
                throwable -> {
                    log.warn("weather-service unavailable: {}", throwable.toString());
                    return Optional.empty();
                });
    }

    private List<String> collectSources(Optional<WeatherDto> weather, Optional<InfoResponse> info) {
        List<String> sources = new ArrayList<>();
        sources.add("Nominatim");
        weather.ifPresent(w -> sources.add("Open-Meteo"));
        info.filter(i -> !i.info().isEmpty()).ifPresent(i -> sources.add("Wikipedia"));
        info.map(InfoResponse::fx).ifPresent(fx -> sources.add(fx.source()));
        return sources;
    }
}