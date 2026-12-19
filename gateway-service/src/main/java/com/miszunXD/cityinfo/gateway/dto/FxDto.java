package com.miszunXD.cityinfo.gateway.dto;

import java.util.Map;

public record FxDto(String localCurrency, Map<String, Double> rates, String source) {
}
