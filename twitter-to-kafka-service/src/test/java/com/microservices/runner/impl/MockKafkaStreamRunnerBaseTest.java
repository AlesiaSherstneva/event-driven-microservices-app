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
    private TwitterToKafkaConfigData config;

    @Mock
    private TwitterKafkaStatusListener listener;

    @Mock
    private ExecutorService executor;

    @Mock
    private Sleeper sleeper;

    protected MockKafkaStreamRunner runner;

    @BeforeEach
    void setUp() {
        runner = new MockKafkaStreamRunner(config, listener, executor, sleeper);
    }
}