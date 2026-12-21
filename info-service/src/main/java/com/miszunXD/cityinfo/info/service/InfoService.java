package com.miszunXD.cityinfo.info.service;

import com.miszunXD.cityinfo.info.client.FrankfurterClient;
import com.miszunXD.cityinfo.info.client.FrankfurterResponse;
import com.miszunXD.cityinfo.info.client.WikipediaClient;
import com.miszunXD.cityinfo.info.client.WikipediaResponse;
import com.miszunXD.cityinfo.info.dto.FxDto;
import com.miszunXD.cityinfo.info.dto.InfoItem;
import com.miszunXD.cityinfo.info.dto.InfoResponse;
import com.miszunXD.cityinfo.info.mapper.InfoMapper;
import com.miszunXD.cityinfo.info.model.CurrencyResolver;
import feign.FeignException;
import io.github.resilience4j.retry.RetryRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class InfoService {

    private static final List<String> CURRENCIES = List.of("PLN", "EUR", "USD");

    private final WikipediaClient wikipediaClient;
    private final InfoMapper infoMapper;
    private final FrankfurterClient frankfurterClient;
    private final CurrencyResolver currencyResolver;
    private final RetryRegistry retryRegistry;

    @Value("${clients.wikipedia.url-template}")
    private String wikipediaUrlTemplate;

    public InfoResponse getInfo(double lat, double lon, String lang, int limit, String country) {
        log.info("Fetching info for lat: {}, lon: {}, country: {}", lat, lon, country);
        List<InfoItem> attractions = findAttractions(lat, lon, lang, limit);
        FxDto fx = findRates(country);
        return new InfoResponse(attractions, fx);
    }

    private List<InfoItem> findAttractions(double lat, double lon, String lang, int limit) {
        URI baseUrl = URI.create(String.format(wikipediaUrlTemplate, lang));
        String coordinates = lat + "|" + lon;
        WikipediaResponse response = retryRegistry.retry("wikipedia")
                .executeSupplier(() -> wikipediaClient.findNearby(baseUrl, coordinates, limit));
        return infoMapper.toInfoItems(response);
    }

    private FxDto findRates(String country) {
        Optional<String> localCurrency = currencyResolver.currencyOf(country);
        if (localCurrency.isEmpty()) {
            return null;
        }
        String base = localCurrency.get();
        String symbols = CURRENCIES.stream()
                .filter(currency -> !currency.equals(base))
                .collect(Collectors.joining(","));
        try {
            FrankfurterResponse response = retryRegistry.retry("frankfurter")
                    .executeSupplier(() -> frankfurterClient.latest(base, symbols));
            return infoMapper.toFxDto(response);
        } catch (FeignException e) {
            return null;
        }
    }
}