package com.trading.api.dto;

public record ErrorResponse(int status, String error, String message) {
}
