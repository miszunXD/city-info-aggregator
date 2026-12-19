package com.miszunXD.cityinfo.gateway.controller;

import com.miszunXD.cityinfo.gateway.dto.CityAggregateResponse;
import com.miszunXD.cityinfo.gateway.service.AggregatorService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/cities")
public class CityAggregateController {

    private final AggregatorService aggregatorService;

    @GetMapping("/{city}")
    public ResponseEntity<CityAggregateResponse> getCity(
            @PathVariable @NotBlank @Size(min = 2, max = 100) String city,
            @RequestParam(defaultValue = "pl") @Pattern(regexp = "[a-z]{2}") String lang,
            @RequestParam(defaultValue = "metric") @Pattern(regexp = "metric|imperial") String units) {

        CityAggregateResponse response = aggregatorService.aggregate(city, lang, units);
        HttpStatus status = response.meta().degraded() ? HttpStatus.PARTIAL_CONTENT : HttpStatus.OK;
        return ResponseEntity.status(status).body(response);
    }
}
