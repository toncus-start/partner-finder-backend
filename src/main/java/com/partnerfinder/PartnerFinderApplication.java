package com.partnerfinder;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PartnerFinderApplication {

    public static void main(String[] args) {
        SpringApplication.run(PartnerFinderApplication.class, args);
    }
}
