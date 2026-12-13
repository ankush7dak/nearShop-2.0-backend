package com.nearShop.java;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class NearShopApplication {
    public static void main(String[] args) {
        SpringApplication.run(NearShopApplication.class, args);
    }
}
