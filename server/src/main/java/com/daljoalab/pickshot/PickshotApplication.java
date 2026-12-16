package com.daljoalab.pickshot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PickshotApplication {

    public static void main(String[] args) {
        SpringApplication.run(PickshotApplication.class, args);
    }
}
