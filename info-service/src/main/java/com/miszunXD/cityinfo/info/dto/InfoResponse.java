package com.miszunXD.cityinfo.info.dto;

import java.util.List;

public record InfoResponse(List<InfoItem> info, FxDto fx) {
}
