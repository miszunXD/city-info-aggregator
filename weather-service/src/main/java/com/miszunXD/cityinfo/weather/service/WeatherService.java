package com.miszunXD.cityinfo.weather.service;

import com.miszunXD.cityinfo.weather.client.OpenMeteoClient;
import com.miszunXD.cityinfo.weather.client.OpenMeteoResponse;
import com.miszunXD.cityinfo.weather.dto.WeatherDto;
import com.miszunXD.cityinfo.weather.mapper.WeatherMapper;
import io.github.resilience4j.retry.RetryRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WeatherService {

    private final OpenMeteoClient openMeteoClient;
    private final WeatherMapper weatherMapper;
    private final RetryRegistry retryRegistry;

    public WeatherDto getWeather(double lat, double lon, String units) {
        String temperatureUnit = "imperial".equals(units) ? "fahrenheit" : "celsius";
        OpenMeteoResponse response = retryRegistry.retry("open-meteo")
                .executeSupplier(() -> openMeteoClient.forecast(lat, lon, temperatureUnit));
        return weatherMapper.toWeatherDto(response);
    }
}
