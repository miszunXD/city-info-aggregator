package com.miszunXD.cityinfo.weather.model;

import lombok.Getter;

import java.util.Arrays;

@Getter
public enum WeatherCondition {

    CLEAR("Clear", 0, 0),
    PARTLY_CLOUDY("Partly cloudy", 1, 2),
    OVERCAST("Overcast", 3, 3),
    FOG("Fog", 45, 48),
    DRIZZLE("Drizzle", 51, 57),
    RAIN("Rain", 61, 67),
    SNOW("Snow", 71, 77),
    RAIN_SHOWERS("Rain showers", 80, 82),
    SNOW_SHOWERS("Snow showers", 85, 86),
    THUNDERSTORM("Thunderstorm", 95, 99),
    UNKNOWN("Unknown", -1, -1);


    private final String description;
    private final int minCode;
    private final int maxCode;

    WeatherCondition(String description, int minCode, int maxCode) {
        this.description = description;
        this.minCode = minCode;
        this.maxCode = maxCode;
    }

    public static WeatherCondition fromCode(int code) {
        return Arrays.stream(values())
                .filter(condition -> code >= condition.minCode && code <= condition.maxCode)
                .findFirst()
                .orElse(UNKNOWN);
    }
}