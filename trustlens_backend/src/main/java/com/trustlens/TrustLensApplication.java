package com.trustlens;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableAsync
@EnableScheduling
public class TrustLensApplication {

    public static void main(String[] args) {
        // Enforce UTC timezone across all application layers
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(TrustLensApplication.class, args);
    }
}
