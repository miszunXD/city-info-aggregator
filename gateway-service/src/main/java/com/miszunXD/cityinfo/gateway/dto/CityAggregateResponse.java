package com.miszunXD.cityinfo.gateway.dto;

import java.util.List;

public record CityAggregateResponse(CityDto city,
                                    WeatherDto weather,
                                    List<InfoItem> info,
                                    FxDto fx,
                                    Meta meta) {
}
