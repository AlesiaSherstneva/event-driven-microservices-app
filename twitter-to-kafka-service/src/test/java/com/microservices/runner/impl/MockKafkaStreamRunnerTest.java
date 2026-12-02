package com.microservices.runner.impl;

import com.microservices.config.TwitterToKafkaConfigData;
import com.microservices.listener.TwitterKafkaStatusListener;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MockKafkaStreamRunnerTest {
    @Mock
    private TwitterToKafkaConfigData config;

    @Mock
    private TwitterKafkaStatusListener listener;

    private MockKafkaStreamRunner runner;

    @BeforeEach
    void setUp() {
        runner = new MockKafkaStreamRunner(config, listener);
    }
}