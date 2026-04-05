package com.Man10h.bookingservice.model.response;

public record ErrorMessage (
    String message,
    String reason,
    int code
){

}
