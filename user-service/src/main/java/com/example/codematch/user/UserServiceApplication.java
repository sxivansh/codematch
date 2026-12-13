package com.example.codematch.user;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

import com.example.codematch.common.EventConfig;
import com.example.codematch.common.HealthController;
import com.example.codematch.common.SecurityConfig;
import com.example.codematch.common.ValidationErrors;

@SpringBootApplication
@Import({ SecurityConfig.class, EventConfig.class, HealthController.class,
        ValidationErrors.class })
public class UserServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
}
