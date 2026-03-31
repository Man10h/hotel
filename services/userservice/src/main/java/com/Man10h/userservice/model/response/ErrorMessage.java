package com.Man10h.userservice.model.response;

public record ErrorMessage (
    String message,
    String error,
    int code
){
}
