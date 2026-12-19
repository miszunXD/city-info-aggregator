package com.miszunXD.cityinfo.gateway.client;

import com.miszunXD.cityinfo.gateway.dto.InfoResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "info-service", url = "${clients.info-service.url}")
public interface InfoServiceClient {

    @GetMapping("/internal/info")
    InfoResponse getInfo(@RequestParam("lat") double lat,
                         @RequestParam("lon") double lon,
                         @RequestParam("lang") String lang,
                         @RequestParam("country") String country);
}
