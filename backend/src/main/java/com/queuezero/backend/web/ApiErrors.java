package com.queuezero.backend.web;

import java.util.Map;

/** Builds the one error format of the API: {"error":{"code":"...","message":"..."}}. */
final class ApiErrors {

    private ApiErrors() {
    }

    static Map<String, Object> body(String code, String message) {
        return Map.of("error", Map.of("code", code, "message", message));
    }

    static String codeFor(int status) {
        return switch (status) {
            case 400 -> "BAD_REQUEST";
            case 401 -> "UNAUTHORIZED";
            case 403 -> "FORBIDDEN";
            case 404 -> "NOT_FOUND";
            case 405 -> "METHOD_NOT_ALLOWED";
            case 409 -> "CONFLICT";
            case 415 -> "UNSUPPORTED_MEDIA_TYPE";
            default -> status >= 500 ? "SERVER_ERROR" : "ERROR";
        };
    }

    static String messageFor(int status) {
        return switch (status) {
            case 400 -> "The request is not valid";
            case 401 -> "Please log in again";
            case 403 -> "You are not allowed to do this";
            case 404 -> "Not found";
            case 405 -> "This method is not supported here";
            default -> status >= 500 ? "Something went wrong on the server" : "Request failed";
        };
    }
}
