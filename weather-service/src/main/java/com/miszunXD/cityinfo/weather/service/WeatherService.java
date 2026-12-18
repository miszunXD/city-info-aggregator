package com.miszunXD.cityinfo.weather.service;

import com.miszunXD.cityinfo.weather.client.OpenMeteoClient;
import com.miszunXD.cityinfo.weather.dto.WeatherDto;
import com.miszunXD.cityinfo.weather.mapper.WeatherMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WeatherService {

    private final OpenMeteoClient openMeteoClient;
    private final WeatherMapper weatherMapper;

    public WeatherDto getWeather(double lat, double lon, String units) {
        String temperatureUnit = "imperial".equals(units) ? "fahrenheit" : "celsius";
        return weatherMapper.toWeatherDto(openMeteoClient.forecast(lat, lon, temperatureUnit));
    }
}
