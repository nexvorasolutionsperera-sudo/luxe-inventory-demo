package com.luxeretail.category.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TimeConfig {

    /** A Clock bean lets tests control the value of createdAt. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
