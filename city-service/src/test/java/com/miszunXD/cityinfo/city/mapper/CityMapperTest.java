package com.miszunXD.cityinfo.city.mapper;

import com.miszunXD.cityinfo.city.client.NominatimPlace;
import com.miszunXD.cityinfo.city.dto.CityDto;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class CityMapperTest {

    private final CityMapper mapper = new CityMapper();

    @Test
    void shouldMapNominatimPlaceToCityDto() {

        NominatimPlace place = new NominatimPlace("Kraków", "50.06", "19.94",
                new NominatimPlace.Address("pl"));

        CityDto result = mapper.toCityDto(place);

        assertThat(result).isEqualTo(new CityDto("Kraków", "PL", 50.06, 19.94));
    }

    @Test
    void shouldReturnNullCountryWhenAddressIsMissing() {

        NominatimPlace place = new NominatimPlace("Kraków", "50.06", "19.94", null);

        CityDto result = mapper.toCityDto(place);

        assertThat(result.country()).isNull();
    }
}
