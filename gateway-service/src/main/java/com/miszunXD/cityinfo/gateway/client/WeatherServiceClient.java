package com.miszunXD.cityinfo.gateway.client;

import com.miszunXD.cityinfo.gateway.dto.WeatherDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "weather-service", url = "${clients.weather-service.url}")
public interface WeatherServiceClient {

    @GetMapping("/internal/weather")
    WeatherDto getWeather(@RequestParam("lat") double lat,
                          @RequestParam("lon") double lon,
                          @RequestParam("units") String units);
}
