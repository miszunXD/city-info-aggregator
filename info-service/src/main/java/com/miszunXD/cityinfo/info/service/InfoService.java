package com.miszunXD.cityinfo.info.service;

import com.miszunXD.cityinfo.info.client.WikipediaClient;
import com.miszunXD.cityinfo.info.dto.InfoItem;
import com.miszunXD.cityinfo.info.dto.InfoResponse;
import com.miszunXD.cityinfo.info.mapper.InfoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InfoService {

    private final WikipediaClient wikipediaClient;
    private final InfoMapper infoMapper;

    public InfoResponse getInfo(double lat, double lon, String lang, int limit) {
        List<InfoItem> attractions = findAttractions(lat, lon, lang, limit);
        return new InfoResponse(attractions, null);
    }

    private List<InfoItem> findAttractions(double lat, double lon, String lang, int limit) {
        URI baseUrl = URI.create("https://" + lang + ".wikipedia.org");
        String coordinates = lat + "|" + lon;
        return infoMapper.toInfoItems(wikipediaClient.findNearby(baseUrl, coordinates, limit));
    }
}
