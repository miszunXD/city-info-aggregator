package com.miszunXD.cityinfo.weather;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import com.miszunXD.cityinfo.weather.dto.WeatherDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WeatherIntegrationTest {

    @RegisterExtension
    static WireMockExtension openMeteo = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void overrideOpenMeteoUrl(DynamicPropertyRegistry registry) {
        registry.add("clients.open-meteo.url", openMeteo::baseUrl);
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void shouldReturnWeatherFromOpenMeteo() {

        openMeteo.stubFor(get(urlPathEqualTo("/v1/forecast"))
                .withQueryParam("temperature_unit", equalTo("celsius"))
                .willReturn(okJson("""
                        {
                          "current": {
                            "temperature_2m": 18.4,
                            "apparent_temperature": 17.9,
                            "weather_code": 3
                          },
                          "hourly": {
                            "time": ["2025-09-23T12:00", "2025-09-23T13:00"],
                            "temperature_2m": [19.2, 19.8]
                          }
                        }
                        """)));


        ResponseEntity<WeatherDto> response = restTemplate.getForEntity(
                "/internal/weather?lat=50.06&lon=19.94&units=metric", WeatherDto.class);


        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);

        WeatherDto body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.temp()).isEqualTo(18.4);
        assertThat(body.feelsLike()).isEqualTo(17.9);
        assertThat(body.condition()).isEqualTo("Overcast");
        assertThat(body.forecastHours()).hasSize(2);
        assertThat(body.forecastHours().get(0).t()).isEqualTo("2025-09-23T12:00Z");

        openMeteo.verify(1, getRequestedFor(urlPathEqualTo("/v1/forecast")));
    }

    @Test
    void shouldRetryAndSucceedAfter503() {
        openMeteo.stubFor(get(urlPathEqualTo("/v1/forecast")).inScenario("retry")
                .whenScenarioStateIs(Scenario.STARTED)
                .willReturn(aResponse().withStatus(503))
                .willSetStateTo("recovered"));

        openMeteo.stubFor(get(urlPathEqualTo("/v1/forecast")).inScenario("retry")
                .whenScenarioStateIs("recovered")
                .willReturn(okJson("""
                    {
                      "current": {"temperature_2m": 5.0, "apparent_temperature": 3.0, "weather_code": 0},
                      "hourly": {"time": ["2026-12-21T12:00"], "temperature_2m": [5.0]}
                    }
                    """)));

        // inne współrzędne niż w pierwszym teście, żeby ominąć cache
        ResponseEntity<WeatherDto> response = restTemplate.getForEntity(
                "/internal/weather?lat=52.52&lon=13.40&units=metric", WeatherDto.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        openMeteo.verify(2, getRequestedFor(urlPathEqualTo("/v1/forecast")));
    }
}