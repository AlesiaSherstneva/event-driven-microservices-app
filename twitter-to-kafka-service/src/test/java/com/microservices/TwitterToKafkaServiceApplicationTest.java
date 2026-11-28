package com.microservices;

import com.microservices.init.StreamInitializer;
import com.microservices.runner.StreamRunner;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import twitter4j.TwitterException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
class TwitterToKafkaServiceApplicationTest {
    @Mock
    private StreamInitializer streamInitializer;

    @Mock
    private StreamRunner streamRunner;

    @InjectMocks
    private TwitterToKafkaServiceApplication application;

    @Test
    void runTwitterToKafkaStreamSuccessfullyTest() throws Exception {
        application.run();

        InOrder inOrder = inOrder(streamInitializer, streamRunner);
        inOrder.verify(streamInitializer).init();
        inOrder.verify(streamRunner).start();
    }

    @Test
    void runTwitterToKafkaStreamWhenInitializerDoesNotStartTest() {
        RuntimeException exception = new IllegalStateException("init failed");
        doThrow(exception).when(streamInitializer).init();

        assertThatThrownBy(() -> application.run())
                .isSameAs(exception);

        verify(streamInitializer).init();
        verifyNoInteractions(streamRunner);
    }

    @Test
    void runTwitterToKafkaStreamWhenRunnerThrewExceptionTest() throws Exception {
        TwitterException exception = new TwitterException("twitter down");
        doThrow(exception).when(streamRunner).start();

        assertThatThrownBy(() -> application.run())
                .isSameAs(exception);

        verify(streamInitializer).init();
        verify(streamRunner).start();
    }

    @AfterEach
    void tearDown() {
        verifyNoMoreInteractions(streamInitializer, streamRunner);
    }
}