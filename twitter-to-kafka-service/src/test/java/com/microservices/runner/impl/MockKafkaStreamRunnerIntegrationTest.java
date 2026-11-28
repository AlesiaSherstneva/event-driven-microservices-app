package com.microservices.runner.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import twitter4j.Status;
import twitter4j.TwitterException;
import twitter4j.TwitterObjectFactory;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

public class MockKafkaStreamRunnerIntegrationTest extends MockKafkaStreamRunnerBaseTest {
    @BeforeEach
    void setUp() {
        when(config.getTwitterKeywords()).thenReturn(List.of("java"));
        when(config.getMockMinTweetLength()).thenReturn(1);
        when(config.getMockMaxTweetLength()).thenReturn(1);
        when(config.getMockSleepMs()).thenReturn(0L);
    }

    @Test
    void startAndNotifyListenerSuccessfullyTest() throws Exception {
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

        doThrow(new RuntimeException(exceptionMessage))
                .when(executor).submit(any(Runnable.class));

        assertThatThrownBy(() -> runner.start())
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining(exceptionMessage);
    }

    @Test
    void startHandleTwitterExceptionTest() throws Exception {
        try (MockedStatic<TwitterObjectFactory> factoryMock =
                     mockStatic(TwitterObjectFactory.class)) {
            factoryMock.when(() -> TwitterObjectFactory.createStatus(anyString()))
                    .thenThrow(new TwitterException("bad json"));

            doAnswer(inv -> {
                inv.<Runnable>getArgument(0).run();
                return null;
            }).when(executor).submit(any(Runnable.class));

            runner.start();

            verifyNoInteractions(listener);
            verify(sleeper, never()).sleep(anyLong());
        }
    }

    @Test
    void stopFinishesCycleSuccessfullyTest() {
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