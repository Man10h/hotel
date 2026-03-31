package com.Man10h.authservice.model.response;

public record ErrorMessage (
    String message,
    String error,
    int code
){
}
