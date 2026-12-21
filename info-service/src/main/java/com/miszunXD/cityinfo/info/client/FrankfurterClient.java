package com.miszunXD.cityinfo.info.client;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "frankfurter", url = "${clients.frankfurter.url}")
public interface FrankfurterClient {

    @Cacheable("frankfurter")
    @GetMapping("/v1/latest")
    FrankfurterResponse latest(@RequestParam("base") String base,
                               @RequestParam("symbols") String symbols);
}
