package com.miszunXD.cityinfo.city.exception;

import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.Instant;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(CityInfoException.class)
    public ProblemDetail handleDomain(CityInfoException e) {
        HttpStatus status = e.getErrorCode().getStatus();
        if (status.is5xxServerError()) {
            log.error("{}: {}", e.getErrorCode(), e.getMessage(), e);
        } else {
            log.warn("{}: {}", e.getErrorCode(), e.getMessage());
        }
        return problem(e.getErrorCode(), e.getMessage());
    }

    @ExceptionHandler(FeignException.class)
    public ProblemDetail handleFeign(FeignException e) {
        log.error("External API failed: status={}, url={}", e.status(), e.request().url());
        return problem(ErrorCode.EXTERNAL_API_ERROR, "External service error");
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception e) {
        log.error("Unexpected error", e);
        return problem(ErrorCode.INTERNAL_ERROR, "Unexpected error");
    }

    private ProblemDetail problem(ErrorCode code, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(code.getStatus(), detail);
        pd.setProperty("errorCode", code.name());
        pd.setProperty("timestamp", Instant.now());
        return pd;
    }
}