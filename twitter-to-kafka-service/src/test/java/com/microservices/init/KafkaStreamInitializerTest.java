package com.microservices.init;

import com.microservices.client.KafkaAdminClient;
import com.microservices.config.KafkaConfigData;
import com.microservices.init.impl.KafkaStreamInitializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KafkaStreamInitializerTest {
    @Mock
    private KafkaConfigData configData;

    @Mock
    private KafkaAdminClient adminClient;

    @InjectMocks
    private KafkaStreamInitializer initializer;

    @Test
    void initStreamSuccessfully() {
        when(configData.getTopicNamesToCreate()).thenReturn(List.of("topic-1", "topic-2"));

        initializer.init();

        InOrder order = inOrder(adminClient);
        order.verify(adminClient).createTopics();
        order.verify(adminClient).checkSchemaRegistry();
    }

    @Test
    void initStreamWhenCreateTopicsFailed() {
        RuntimeException exception = new IllegalStateException("Kafka is unavailable");

        doThrow(exception).when(adminClient).createTopics();

        assertThatThrownBy(() -> initializer.init())
                .isSameAs(exception);

        verify(adminClient).createTopics();
        verify(adminClient, never()).checkSchemaRegistry();
    }

    @Test
    void initStreamWhenCheckSchemaRegistryFailed() {
        RuntimeException exception = new IllegalStateException("Schema registry down");

        doThrow(exception).when(adminClient).checkSchemaRegistry();

        assertThatThrownBy(() -> initializer.init())
                .isSameAs(exception);

        verify(adminClient).createTopics();
        verify(adminClient).checkSchemaRegistry();
    }

    @AfterEach
    void tearDown() {
        verifyNoMoreInteractions(adminClient);
    }
}