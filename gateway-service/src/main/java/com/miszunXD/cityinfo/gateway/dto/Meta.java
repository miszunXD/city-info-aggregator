package com.miszunXD.cityinfo.gateway.dto;

import java.time.Instant;
import java.util.List;

public record Meta(Instant requestedAt, List<String> sources, boolean degraded, List<String> warnings) {
}
