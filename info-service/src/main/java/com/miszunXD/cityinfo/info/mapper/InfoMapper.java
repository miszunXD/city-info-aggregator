package com.miszunXD.cityinfo.info.mapper;

import com.miszunXD.cityinfo.info.client.FrankfurterResponse;
import com.miszunXD.cityinfo.info.client.WikipediaResponse;
import com.miszunXD.cityinfo.info.dto.FxDto;
import com.miszunXD.cityinfo.info.dto.InfoItem;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class InfoMapper {

    public List<InfoItem> toInfoItems(WikipediaResponse response) {
        if (response == null || response.query() == null || response.query().pages() == null) {
            return List.of();
        }
        return response.query().pages().stream()
                .map(this::toInfoItem)
                .toList();
    }

    public FxDto toFxDto(FrankfurterResponse response) {
        return new FxDto(response.base(), response.rates(), "Frankfurter");
    }

    private InfoItem toInfoItem(WikipediaResponse.Page page) {
        String imageUrl = page.thumbnail() != null ? page.thumbnail().source() : null;
        return new InfoItem(page.title(), page.extract(), page.url(), imageUrl);
    }
}
