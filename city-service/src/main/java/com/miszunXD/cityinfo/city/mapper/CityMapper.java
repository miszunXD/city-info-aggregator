package com.miszunXD.cityinfo.city.mapper;

import com.miszunXD.cityinfo.city.client.NominatimPlace;
import com.miszunXD.cityinfo.city.dto.CityDto;
import org.springframework.stereotype.Component;

@Component
public class CityMapper {

    public CityDto toCityDto(NominatimPlace place) {
        return new CityDto(
                place.name(),
                extractCountryCode(place),
                Double.parseDouble(place.lat()),
                Double.parseDouble(place.lon()));
    }

    private String extractCountryCode(NominatimPlace place) {
        if (place.address() == null || place.address().countryCode() == null) {
            return null;
        }
        return place.address().countryCode().toUpperCase();
    }
}
