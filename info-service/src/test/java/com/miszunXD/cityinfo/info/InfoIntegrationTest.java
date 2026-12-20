package com.miszunXD.cityinfo.info;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.miszunXD.cityinfo.info.dto.InfoResponse;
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
import static com.github.tomakehurst.wiremock.client.WireMock.notFound;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class InfoIntegrationTest {

    @RegisterExtension
    static WireMockExtension wikipedia = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @RegisterExtension
    static WireMockExtension frankfurter = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void overrideUrls(DynamicPropertyRegistry registry) {
        registry.add("clients.wikipedia.url-template", wikipedia::baseUrl);
        registry.add("clients.frankfurter.url", frankfurter::baseUrl);
    }

    @Autowired
    private TestRestTemplate restTemplate;

    private static final String WIKIPEDIA_JSON = """
            {
              "query": {
                "pages": [
                  {
                    "title": "Rynek Główny w Krakowie",
                    "extract": "Główny plac Starego Miasta w Krakowie.",
                    "fullurl": "https://pl.wikipedia.org/wiki/Rynek_G%C5%82%C3%B3wny_w_Krakowie",
                    "thumbnail": { "source": "https://upload.wikimedia.org/rynek.jpg" }
                  },
                  {
                    "title": "Sukiennice",
                    "extract": "Budynek handlowy na Rynku Głównym.",
                    "fullurl": "https://pl.wikipedia.org/wiki/Sukiennice"
                  }
                ]
              }
            }
            """;

    @Test
    void shouldReturnAttractionsAndRates() {
        // given
        wikipedia.stubFor(get(urlPathEqualTo("/w/api.php"))
                .withQueryParam("ggscoord", equalTo("50.06|19.94"))
                .willReturn(okJson(WIKIPEDIA_JSON)));

        frankfurter.stubFor(get(urlPathEqualTo("/v1/latest"))
                .withQueryParam("base", equalTo("PLN"))
                .willReturn(okJson("""
                        {
                          "amount": 1.0,
                          "base": "PLN",
                          "date": "2026-12-18",
                          "rates": { "EUR": 0.23, "USD": 0.25 }
                        }
                        """)));

        // when
        ResponseEntity<InfoResponse> response = restTemplate.getForEntity(
                "/internal/info?lat=50.06&lon=19.94&lang=pl&limit=3&country=PL", InfoResponse.class);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);

        InfoResponse body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.info()).hasSize(2);
        assertThat(body.info().get(0).title()).isEqualTo("Rynek Główny w Krakowie");
        assertThat(body.info().get(0).imageUrl()).isEqualTo("https://upload.wikimedia.org/rynek.jpg");
        assertThat(body.info().get(1).imageUrl()).isNull();

        assertThat(body.fx().localCurrency()).isEqualTo("PLN");
        assertThat(body.fx().rates()).containsEntry("EUR", 0.23).containsEntry("USD", 0.25);
        assertThat(body.fx().source()).isEqualTo("Frankfurter");

        wikipedia.verify(1, getRequestedFor(urlPathEqualTo("/w/api.php"))
                .withHeader("User-Agent", containing("city-info-aggregator")));
    }

    @Test
    void shouldReturnAttractionsWithoutFxWhenCurrencyNotSupported() {
        // given
        wikipedia.stubFor(get(urlPathEqualTo("/w/api.php"))
                .willReturn(okJson(WIKIPEDIA_JSON)));

        frankfurter.stubFor(get(urlPathEqualTo("/v1/latest"))
                .willReturn(notFound()));

        // when
        ResponseEntity<InfoResponse> response = restTemplate.getForEntity(
                "/internal/info?lat=-1.29&lon=36.82&lang=pl&limit=3&country=KE", InfoResponse.class);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().info()).hasSize(2);
        assertThat(response.getBody().fx()).isNull();
    }
}