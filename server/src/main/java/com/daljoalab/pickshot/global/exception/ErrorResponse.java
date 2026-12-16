package com.daljoalab.pickshot.global.exception;

/** 공통 오류 형식: { "error": { "code": "...", "message": "한국어" } } */
public record ErrorResponse(Body error) {

    public record Body(String code, String message) {
    }

    public static ErrorResponse of(String code, String message) {
        return new ErrorResponse(new Body(code, message));
    }
}
