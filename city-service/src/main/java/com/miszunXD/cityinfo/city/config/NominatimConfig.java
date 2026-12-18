package com.miszunXD.cityinfo.city.config;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

public class NominatimConfig {

    @Bean
    public RequestInterceptor userAgentInterceptor(
            @Value("${clients.nominatim.user-agent}") String userAgent) {
        return template -> template.header("User-Agent", userAgent);
    }
}