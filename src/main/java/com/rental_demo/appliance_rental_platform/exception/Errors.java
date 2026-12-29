package com.rental.platform.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class Errors {
    private Errors() {}
    static ResponseStatusException notFound(String what) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, what + " not found");
    }
    static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
    static ResponseStatusException forbidden() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "Not allowed");
    }
}
