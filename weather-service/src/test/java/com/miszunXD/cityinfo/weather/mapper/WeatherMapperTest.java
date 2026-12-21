package com.miszunXD.cityinfo.weather.mapper;

import com.miszunXD.cityinfo.weather.client.OpenMeteoResponse;
import com.miszunXD.cityinfo.weather.dto.HourlyTemperature;
import com.miszunXD.cityinfo.weather.dto.WeatherDto;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class WeatherMapperTest {

    private final WeatherMapper mapper = new WeatherMapper();

    @Test
    void shouldMapOpenMeteoResponseToWeatherDto() {

        OpenMeteoResponse response = new OpenMeteoResponse(
                new OpenMeteoResponse.Current(12.0, 13.0, 0),
                new OpenMeteoResponse.Hourly(
                        List.of("2026-12-20T12:00", "2026-12-20T13:00"),
                        List.of(12.5, 13.5)));

        WeatherDto result = mapper.toWeatherDto(response);

        assertThat(result.temp()).isEqualTo(12.0);
        assertThat(result.feelsLike()).isEqualTo(13.0);
        assertThat(result.condition()).isEqualTo("Clear");
        assertThat(result.forecastHours()).containsExactly(
                new HourlyTemperature("2026-12-20T12:00Z", 12.5),
                new HourlyTemperature("2026-12-20T13:00Z", 13.5));
    }
}
