package com.miszunXD.cityinfo.info.config;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

public class WikipediaConfig {

    @Bean
    public RequestInterceptor userAgentInterceptor(
            @Value("${clients.wikipedia.user-agent}") String userAgent) {
                return template -> template.header("User-Agent", userAgent);
    }
}
