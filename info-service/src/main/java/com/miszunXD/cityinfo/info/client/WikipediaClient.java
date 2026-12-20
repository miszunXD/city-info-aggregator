package com.miszunXD.cityinfo.info.client;

import com.miszunXD.cityinfo.info.config.WikipediaConfig;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.net.URI;

@FeignClient(name = "wikipedia",
             url = "${clients.wikipedia.url}",
             configuration = WikipediaConfig.class)
public interface WikipediaClient {

    @Cacheable("wikipedia")
    @GetMapping("/w/api.php?action=query&generator=geosearch&ggsradius=10000"
            + "&prop=extracts%7Cpageimages%7Cinfo&exintro=1&explaintext=1&exsentences=2&exlimit=max"
            + "&piprop=thumbnail&pithumbsize=400&inprop=url&format=json&formatversion=2")
    WikipediaResponse findNearby(URI baseUrl,
                                 @RequestParam("ggscoord") String coordinates,
                                 @RequestParam("ggslimit") int limit);
}
