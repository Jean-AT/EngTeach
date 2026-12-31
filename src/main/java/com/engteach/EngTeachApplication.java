package com.engteach;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class EngTeachApplication {

    public static void main(String[] args) {
        SpringApplication.run(EngTeachApplication.class, args);
    }
}
