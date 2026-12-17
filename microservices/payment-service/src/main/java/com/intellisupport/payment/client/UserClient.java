
package com.intellisupport.payment.client;
import com.intellisupport.payment.Configuration.FeignConfig;
import com.intellisupport.payment.dto.response.UserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "AUTH-SERVICE",
        url = "http://localhost:8086",
        path = "/api/v1/auth",
        configuration = FeignConfig.class
)
public interface UserClient {

    @GetMapping("/{id}")
    UserResponse getUserById(@PathVariable("id") int id);
}