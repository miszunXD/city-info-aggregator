package com.miszunXD.cityinfo.weather.mapper;

import com.miszunXD.cityinfo.weather.client.OpenMeteoResponse;
import com.miszunXD.cityinfo.weather.dto.HourlyTemperature;
import com.miszunXD.cityinfo.weather.dto.WeatherDto;
import com.miszunXD.cityinfo.weather.model.WeatherCondition;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class WeatherMapper {

    public WeatherDto toWeatherDto(OpenMeteoResponse response) {
        OpenMeteoResponse.Current current = response.current();
        return new WeatherDto(
                current.temperature(),
                current.apparentTemperature(),
                WeatherCondition.fromCode(current.weatherCode()).getDescription(),
                toHourly(response.hourly())
        );
    }

    private List<HourlyTemperature> toHourly(OpenMeteoResponse.Hourly hourly) {
        List<HourlyTemperature> result = new ArrayList<>();

        for (int i = 0; i < hourly.time().size(); i++) {
            String time = hourly.time().get(i) + "Z";
            double temperature = hourly.temperature().get(i);
            result.add(new HourlyTemperature(time, temperature));
        }

        return result;
    }
}
