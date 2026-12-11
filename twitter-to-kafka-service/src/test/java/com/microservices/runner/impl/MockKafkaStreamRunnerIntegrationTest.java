package com.microservices.runner.impl;

import org.junit.jupiter.api.Test;
import twitter4j.Status;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class MockKafkaStreamRunnerIntegrationTest extends MockKafkaStreamRunnerBaseTest {
    @Test
    void startAndNotifyListenerSuccessfullyTest() throws Exception {
        when(config.getTwitterKeywords()).thenReturn(List.of("java"));
        when(config.getMockMinTweetLength()).thenReturn(1);
        when(config.getMockMaxTweetLength()).thenReturn(1);
        when(config.getMockSleepMs()).thenReturn(0L);

        doAnswer(inv -> {
            inv.<Runnable>getArgument(0).run();
            return null;
        }).when(executor).submit(any(Runnable.class));

        doThrow(new InterruptedException("stop")).when(sleeper).sleep(anyLong());

        runner.start();

        verify(listener, times(1)).onStatus(any(Status.class));
        verify(sleeper).sleep(0L);
    }

    @Test
    void startHandleRuntimeExceptionTest() {
        String exceptionMessage = "Executor threw exception";

        when(config.getTwitterKeywords()).thenReturn(List.of("java"));
        when(config.getMockMinTweetLength()).thenReturn(1);
        when(config.getMockMaxTweetLength()).thenReturn(1);
        when(config.getMockSleepMs()).thenReturn(0L);

        doThrow(new RuntimeException(exceptionMessage))
                .when(executor).submit(any(Runnable.class));

        assertThatThrownBy(() -> runner.start())
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining(exceptionMessage);
    }

    @Test
    void stopFinishesCycleSuccessfullyTest() {
        when(config.getTwitterKeywords()).thenReturn(List.of("java"));
        when(config.getMockMinTweetLength()).thenReturn(1);
        when(config.getMockMaxTweetLength()).thenReturn(1);
        when(config.getMockSleepMs()).thenReturn(0L);

        doAnswer(inv -> {
            Runnable task = inv.getArgument(0);
            new Thread(task).start();
            return null;
        }).when(executor).submit(any(Runnable.class));

        runner.start();

        await().atMost(Duration.ofSeconds(2)).untilAsserted(() ->
                verify(listener, atLeastOnce()).onStatus(any(Status.class))
        );

        runner.stop();
    }
}