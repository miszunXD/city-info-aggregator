package com.miszunXD.cityinfo.weather.client;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "open-meteo", url = "${clients.open-meteo.url}")
public interface OpenMeteoClient {

    @Cacheable("open-meteo")
    @GetMapping("/v1/forecast?current=temperature_2m,apparent_temperature,weather_code"
            + "&hourly=temperature_2m&forecast_hours=24&timezone=UTC")
    OpenMeteoResponse forecast(@RequestParam("latitude") double lat,
                               @RequestParam("longitude") double lon,
                               @RequestParam("temperature_unit") String temperatureUnit);
}