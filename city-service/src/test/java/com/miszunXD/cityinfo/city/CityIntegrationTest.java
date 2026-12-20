package com.miszunXD.cityinfo.city;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.miszunXD.cityinfo.city.dto.CityDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CityIntegrationTest {

    @RegisterExtension
    static WireMockExtension nominatim = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void overrideNominatimUrl(DynamicPropertyRegistry registry) {
        registry.add("clients.nominatim.url", nominatim::baseUrl);
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void shouldReturnCityFromNominatim() {
        // given
        nominatim.stubFor(get(urlPathEqualTo("/search"))
                .withQueryParam("q", equalTo("Krakow"))
                .withQueryParam("accept-language", equalTo("pl"))
                .willReturn(okJson("""
                        [
                          {
                            "name": "Kraków",
                            "lat": "50.0469",
                            "lon": "19.9971",
                            "address": { "country_code": "pl" }
                          }
                        ]
                        """)));

        // when
        ResponseEntity<CityDto> response = restTemplate.getForEntity(
                "/internal/city?query=Krakow&lang=pl", CityDto.class);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(new CityDto("Kraków", "PL", 50.0469, 19.9971));

        nominatim.verify(1, getRequestedFor(urlPathEqualTo("/search"))
                .withHeader("User-Agent", containing("city-info-aggregator")));
    }

    @Test
    void shouldReturn404WhenCityNotFound() {
        // given
        nominatim.stubFor(get(urlPathEqualTo("/search"))
                .willReturn(okJson("[]")));

        // when
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/internal/city?query=Xyzabc&lang=pl", String.class);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).contains("CITY_NOT_FOUND");
    }
}