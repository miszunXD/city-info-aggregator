package com.miszunXD.cityinfo.gateway;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.miszunXD.cityinfo.gateway.dto.CityAggregateResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.notFound;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayIntegrationTest {

    @RegisterExtension
    static WireMockExtension services = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void overrideServiceUrls(DynamicPropertyRegistry registry) {
        registry.add("clients.city-service.url", services::baseUrl);
        registry.add("clients.weather-service.url", services::baseUrl);
        registry.add("clients.info-service.url", services::baseUrl);
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void shouldReturnFullAggregate() {
        // given
        stubCity();
        stubWeather();
        stubInfo();

        // when
        ResponseEntity<CityAggregateResponse> response = restTemplate.getForEntity(
                "/api/cities/Krakow?lang=pl&units=metric", CityAggregateResponse.class);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);

        CityAggregateResponse body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.city().name()).isEqualTo("Kraków");
        assertThat(body.weather().condition()).isEqualTo("Overcast");
        assertThat(body.info()).hasSize(1);
        assertThat(body.fx().localCurrency()).isEqualTo("PLN");
        assertThat(body.meta().degraded()).isFalse();
        assertThat(body.meta().warnings()).isEmpty();
        assertThat(body.meta().sources())
                .containsExactly("Nominatim", "Open-Meteo", "Wikipedia", "Frankfurter");
    }

    @Test
    void shouldReturnPartialContentWhenInfoServiceFails() {
        // given
        stubCity();
        stubWeather();
        services.stubFor(get(urlPathEqualTo("/internal/info"))
                .willReturn(serverError()));

        // when
        ResponseEntity<CityAggregateResponse> response = restTemplate.getForEntity(
                "/api/cities/Krakow?lang=pl&units=metric", CityAggregateResponse.class);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.PARTIAL_CONTENT);

        CityAggregateResponse body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.weather()).isNotNull();
        assertThat(body.info()).isNull();
        assertThat(body.fx()).isNull();
        assertThat(body.meta().degraded()).isTrue();
        assertThat(body.meta().warnings()).containsExactly("info-service unavailable");
    }

    @Test
    void shouldReturn404WhenCityNotFound() {
        // given
        services.stubFor(get(urlPathEqualTo("/internal/city"))
                .willReturn(notFound()));

        // when
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/api/cities/Xyzabc", String.class);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).contains("CITY_NOT_FOUND");
    }

    private void stubCity() {
        services.stubFor(get(urlPathEqualTo("/internal/city"))
                .willReturn(okJson("""
                        { "name": "Kraków", "country": "PL", "lat": 50.06, "lon": 19.94 }
                        """)));
    }

    private void stubWeather() {
        services.stubFor(get(urlPathEqualTo("/internal/weather"))
                .willReturn(okJson("""
                        {
                          "temp": 18.4,
                          "feelsLike": 17.9,
                          "condition": "Overcast",
                          "forecastHours": [ { "t": "2025-09-23T12:00Z", "temp": 19.2 } ]
                        }
                        """)));
    }

    private void stubInfo() {
        services.stubFor(get(urlPathEqualTo("/internal/info"))
                .willReturn(okJson("""
                        {
                          "info": [
                            { "title": "Sukiennice", "snippet": "Budynek handlowy.",
                              "url": "https://pl.wikipedia.org/wiki/Sukiennice", "imageUrl": null }
                          ],
                          "fx": { "localCurrency": "PLN", "rates": { "EUR": 0.23 }, "source": "Frankfurter" }
                        }
                        """)));
    }
}