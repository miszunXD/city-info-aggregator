package com.miszunXD.cityinfo.weather.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;


public class WeatherConditionTest {

    @Test
    void shouldReturnRainForCode63() {
        WeatherCondition result = WeatherCondition.fromCode(63);

        assertThat(result).isEqualTo(WeatherCondition.RAIN);
    }

    @Test
    void shouldReturnUnknownForUnmappedCode() {
        WeatherCondition result = WeatherCondition.fromCode(999);

        assertThat(result).isEqualTo(WeatherCondition.UNKNOWN);
    }

    @Test
    void shouldReturnClearForCode0() {
        WeatherCondition result = WeatherCondition.fromCode(0);

        assertThat(result).isEqualTo(WeatherCondition.CLEAR);
    }

    @Test
    void shouldReturnDrizzleForCode51() {
        WeatherCondition result = WeatherCondition.fromCode(51);

        assertThat(result).isEqualTo(WeatherCondition.DRIZZLE);
    }
}
