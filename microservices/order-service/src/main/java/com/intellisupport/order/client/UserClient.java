package com.intellisupport.order.client;

import com.intellisupport.order.DTO.response.UserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(
        name = "AUTH-SERVICE",
        url = "http://localhost:8086",
        path = "/api/v1/auth"
)
public interface UserClient {

    @GetMapping("/{id}")
    UserResponse getUserById(@PathVariable("id") int id);
}