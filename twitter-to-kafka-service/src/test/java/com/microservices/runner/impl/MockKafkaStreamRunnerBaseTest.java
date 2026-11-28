package com.microservices.runner.impl;

import com.microservices.config.TwitterToKafkaConfigData;
import com.microservices.listener.TwitterKafkaStatusListener;
import com.microservices.util.Sleeper;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.concurrent.ExecutorService;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = MockKafkaStreamRunner.class)
public class MockKafkaStreamRunnerBaseTest {
    @MockitoBean
    protected TwitterToKafkaConfigData config;

    @MockitoBean
    protected TwitterKafkaStatusListener listener;

    @MockitoBean
    protected ExecutorService executor;

    @MockitoBean
    protected Sleeper sleeper;

    @Autowired
    protected MockKafkaStreamRunner runner;
}