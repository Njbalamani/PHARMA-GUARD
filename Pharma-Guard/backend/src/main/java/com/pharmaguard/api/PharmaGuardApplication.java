package com.pharmaguard.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class PharmaGuardApplication {

    public static void main(String[] args) {
        SpringApplication.run(PharmaGuardApplication.class, args);
    }
}
