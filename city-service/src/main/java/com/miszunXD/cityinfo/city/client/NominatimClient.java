package com.miszunXD.cityinfo.city.client;

import com.miszunXD.cityinfo.city.config.NominatimConfig;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "nominatim",
             url = "${clients.nominatim.url}",
             configuration = NominatimConfig.class)
public interface NominatimClient {

    @Cacheable("nominatim")
    @GetMapping("/search?format=jsonv2&addressdetails=1&limit=1&featureType=city")
    List<NominatimPlace> search(@RequestParam("q") String query,
                                @RequestParam("accept-language") String language);
}