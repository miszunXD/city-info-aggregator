package com.miszunXD.cityinfo.info.model;

import org.springframework.stereotype.Component;

import java.util.Currency;
import java.util.IllformedLocaleException;
import java.util.Locale;
import java.util.Optional;

@Component
public class CurrencyResolver {

    public Optional<String> currencyOf(String countryCode) {
        try {
            Locale locale = new Locale.Builder().setRegion(countryCode).build();
            Currency currency = Currency.getInstance(locale);
            return Optional.ofNullable(currency).map(Currency::getCurrencyCode);
        } catch (IllegalArgumentException | IllformedLocaleException e) {
            return Optional.empty();
        }
    }
}
