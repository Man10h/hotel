package com.Man10h.userservice.model.request;

public record UserRegisterRequest (
     String email,
     String password,
     String fullName,
     String phone,
     String gender
){

}
