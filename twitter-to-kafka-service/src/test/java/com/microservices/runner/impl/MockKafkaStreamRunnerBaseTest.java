package com.microservices.runner.impl;

import com.microservices.config.TwitterToKafkaConfigData;
import com.microservices.listener.TwitterKafkaStatusListener;
import com.microservices.util.Sleeper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.concurrent.ExecutorService;

@ExtendWith(MockitoExtension.class)
public class MockKafkaStreamRunnerBaseTest {
    @Mock
    protected TwitterToKafkaConfigData config;

    @Mock
    protected TwitterKafkaStatusListener listener;

    @Mock
    protected ExecutorService executor;

    @Mock
    protected Sleeper sleeper;

    protected MockKafkaStreamRunner runner;

    @BeforeEach
    void setUp() {
        runner = new MockKafkaStreamRunner(config, listener, executor, sleeper);
    }
}