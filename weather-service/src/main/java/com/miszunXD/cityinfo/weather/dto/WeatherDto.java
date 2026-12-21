package com.miszunXD.cityinfo.weather.dto;

import java.util.List;

public record WeatherDto(double temp, double feelsLike, String condition, List<HourlyTemperature> forecastHours) {
}