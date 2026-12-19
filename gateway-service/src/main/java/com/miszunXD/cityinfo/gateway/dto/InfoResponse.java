package com.miszunXD.cityinfo.gateway.dto;

import java.util.List;

public record InfoResponse(List<InfoItem> info, FxDto fx) {
}
