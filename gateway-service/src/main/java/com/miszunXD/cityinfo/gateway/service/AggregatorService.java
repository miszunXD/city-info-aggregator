package com.miszunXD.cityinfo.gateway.service;

import com.miszunXD.cityinfo.gateway.client.CityServiceClient;
import com.miszunXD.cityinfo.gateway.client.InfoServiceClient;
import com.miszunXD.cityinfo.gateway.client.WeatherServiceClient;
import com.miszunXD.cityinfo.gateway.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

@Service
@RequiredArgsConstructor
public class AggregatorService {

    private final CityServiceClient cityServiceClient;
    private final InfoServiceClient infoServiceClient;
    private final WeatherServiceClient weatherServiceClient;
    private final ExecutorService aggregatorExecutor;

    public CityAggregateResponse aggregate(String city, String lang, String units) {
        Instant requestedAt = Instant.now();

        CityDto cityDto = cityServiceClient.getCity(city, lang);

        CompletableFuture<WeatherDto> weatherFuture = CompletableFuture.supplyAsync(
                () -> weatherServiceClient.getWeather(cityDto.lat(), cityDto.lon(), units),
                aggregatorExecutor);

        CompletableFuture<InfoResponse> infoFuture = CompletableFuture.supplyAsync(
                () -> infoServiceClient.getInfo(cityDto.lat(), cityDto.lon(), lang, cityDto.country()),
                aggregatorExecutor);

        WeatherDto weather = weatherFuture.join();
        InfoResponse info = infoFuture.join();

        Meta meta = new Meta(requestedAt, collectSources(weather, info), false);
        return new CityAggregateResponse(cityDto, weather, info.info(), info.fx(), meta);
    }

    private List<String> collectSources(WeatherDto weather, InfoResponse info) {
        List<String> sources = new ArrayList<>();
        sources.add("Nominatim");
        if (weather != null) {
            sources.add("Open-Meteo");
        }
        if (info != null && !info.info().isEmpty()) {
            sources.add("Wikipedia");
        }
        if (info != null && info.fx() != null) {
            sources.add(info.fx().source());
        }
        return sources;
    }
}