package com.miszunXD.cityinfo.gateway.client;

import com.miszunXD.cityinfo.gateway.dto.CityDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "city-service", url = "${clients.city-service.url}")
public interface CityServiceClient {

    @GetMapping("/internal/city")
    CityDto getCity(@RequestParam("query") String query,
                    @RequestParam("lang") String lang);
}
