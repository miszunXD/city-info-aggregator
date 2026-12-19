package com.miszunXD.cityinfo.info.dto;

import java.util.Map;

public record FxDto(String localCurrency, Map<String, Double> rates, String source) {
}
