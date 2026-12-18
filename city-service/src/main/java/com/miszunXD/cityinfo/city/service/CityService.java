package com.miszunXD.cityinfo.city.service;

import com.miszunXD.cityinfo.city.client.NominatimClient;
import com.miszunXD.cityinfo.city.dto.CityDto;
import com.miszunXD.cityinfo.city.exception.CityNotFoundException;
import com.miszunXD.cityinfo.city.mapper.CityMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CityService {

    private final NominatimClient nominatimClient;
    private final CityMapper cityMapper;

    public CityDto findCity(String query, String lang) {
        return nominatimClient.search(query, lang).stream()
                .findFirst()
                .map(cityMapper::toCityDto)
                .orElseThrow(() -> new CityNotFoundException(query));
    }
}