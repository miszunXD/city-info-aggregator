package com.miszunXD.cityinfo.info.controller;

import com.miszunXD.cityinfo.info.dto.InfoResponse;
import com.miszunXD.cityinfo.info.service.InfoService;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
public class InfoController {

    private final InfoService infoService;

    @GetMapping("/info")
    public InfoResponse getInfo(
            @RequestParam @DecimalMin("-90") @DecimalMax("90") double lat,
            @RequestParam @DecimalMin("-180") @DecimalMax("180") double lon,
            @RequestParam(defaultValue = "pl") @Pattern(regexp = "[a-z]{2}") String lang,
            @RequestParam(defaultValue = "3") @Min(1) @Max(10) int limit,
            @RequestParam @Pattern(regexp = "[A-Z]{2}") String country) {
        return infoService.getInfo(lat, lon, lang, limit, country);
    }
}
