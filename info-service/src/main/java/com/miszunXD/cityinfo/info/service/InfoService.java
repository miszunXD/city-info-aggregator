package com.miszunXD.cityinfo.info.service;

import com.miszunXD.cityinfo.info.client.FrankfurterClient;
import com.miszunXD.cityinfo.info.client.WikipediaClient;
import com.miszunXD.cityinfo.info.dto.FxDto;
import com.miszunXD.cityinfo.info.dto.InfoItem;
import com.miszunXD.cityinfo.info.dto.InfoResponse;
import com.miszunXD.cityinfo.info.mapper.InfoMapper;
import com.miszunXD.cityinfo.info.model.CurrencyResolver;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InfoService {

    private static final List<String> CURRENCIES = List.of("PLN", "EUR", "USD");

    private final WikipediaClient wikipediaClient;
    private final InfoMapper infoMapper;
    private final FrankfurterClient frankfurterClient;
    private final CurrencyResolver currencyResolver;

    public InfoResponse getInfo(double lat, double lon, String lang, int limit, String country) {
        List<InfoItem> attractions = findAttractions(lat, lon, lang, limit);
        FxDto fx = findRates(country);
        return new InfoResponse(attractions, fx);
    }

    private List<InfoItem> findAttractions(double lat, double lon, String lang, int limit) {
        URI baseUrl = URI.create("https://" + lang + ".wikipedia.org");
        String coordinates = lat + "|" + lon;
        return infoMapper.toInfoItems(wikipediaClient.findNearby(baseUrl, coordinates, limit));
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
            return infoMapper.toFxDto(frankfurterClient.latest(base, symbols));
        } catch (FeignException e) {
            return null;
        }
    }
}
