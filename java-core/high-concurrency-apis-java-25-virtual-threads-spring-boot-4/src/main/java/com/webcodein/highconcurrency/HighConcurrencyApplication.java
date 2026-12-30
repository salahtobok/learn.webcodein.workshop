package com.webcodein.highconcurrency;

import com.webcodein.highconcurrency.config.ConcurrencyProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(ConcurrencyProperties.class)
public class HighConcurrencyApplication {

    public static void main(String[] args) {
        SpringApplication.run(HighConcurrencyApplication.class, args);
    }
}
