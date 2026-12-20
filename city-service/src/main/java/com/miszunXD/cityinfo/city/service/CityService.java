package com.miszunXD.cityinfo.city.service;

import com.miszunXD.cityinfo.city.client.NominatimClient;
import com.miszunXD.cityinfo.city.client.NominatimPlace;
import com.miszunXD.cityinfo.city.dto.CityDto;
import com.miszunXD.cityinfo.city.exception.CityNotFoundException;
import com.miszunXD.cityinfo.city.mapper.CityMapper;
import io.github.resilience4j.retry.RetryRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CityService {

    private final NominatimClient nominatimClient;
    private final CityMapper cityMapper;
    private final RetryRegistry retryRegistry;

    public CityDto findCity(String query, String lang) {
        String normalizedQuery = query.trim().toLowerCase();
        log.info("Looking up city: {}", normalizedQuery);
        List<NominatimPlace> places = retryRegistry.retry("nominatim")
                .executeSupplier(() -> nominatimClient.search(normalizedQuery, lang));
        return places.stream()
                .findFirst()
                .map(cityMapper::toCityDto)
                .orElseThrow(() -> new CityNotFoundException(query));
    }
}