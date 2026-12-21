package com.miszunXD.cityinfo.city.exception;

public class CityNotFoundException extends CityInfoException {

    public CityNotFoundException(String query) {
        super(ErrorCode.CITY_NOT_FOUND, "City not found: " + query);

    }
}