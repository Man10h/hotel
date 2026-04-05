package com.Man10h.roomservice.model.response;

public record ErrorMessage (
    String message,
    String error,
    int code
){
}
