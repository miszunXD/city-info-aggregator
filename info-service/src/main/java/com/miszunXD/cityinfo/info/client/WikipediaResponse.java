package com.miszunXD.cityinfo.info.client;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record WikipediaResponse(Query query) {

    public record Query(List<Page> pages) {}

    public record Page(String title, String extract, @JsonProperty("fullurl") String url, Thumbnail thumbnail) {}

    public record Thumbnail(String source) {}
}
