package com.miszunXD.cityinfo.city.controller;

import com.miszunXD.cityinfo.city.dto.CityDto;
import com.miszunXD.cityinfo.city.service.CityService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
public class CityController {

    private final CityService cityService;

    @GetMapping("/city")
    public CityDto getCity(@RequestParam @NotBlank @Size(min = 2, max = 100) String query,
                           @RequestParam(defaultValue = "pl") String lang) {
        return cityService.findCity(query, lang);
    }
}