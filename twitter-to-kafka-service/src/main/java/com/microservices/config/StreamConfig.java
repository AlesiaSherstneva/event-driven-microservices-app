package com.microservices.config;

import com.microservices.util.Sleeper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class StreamConfig {
    @Bean
    public Sleeper sleeper() {
        return Thread::sleep;
    }

    @Bean(destroyMethod = "shutdownNow")
    public ExecutorService mockStreamExecutor() {
        return Executors.newSingleThreadExecutor();
    }
}