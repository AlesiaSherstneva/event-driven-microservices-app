package com.microservices.consumer.impl;

import com.microservices.avro.model.TwitterAvroModel;
import com.microservices.client.KafkaAdminClient;
import com.microservices.config.KafkaConfigData;
import com.microservices.config.KafkaConsumerConfigData;
import com.microservices.elastic.model.impl.TwitterIndexModel;
import com.microservices.service.ElasticIndexClient;
import com.microservices.transformer.AvroToElasticModelTransformer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TwitterKafkaConsumer.class)
class TwitterKafkaConsumerTest {
    @MockitoBean
    private KafkaListenerEndpointRegistry endpointRegistry;

    @MockitoBean
    private KafkaAdminClient adminClient;

    @MockitoBean
    private KafkaConfigData configData;

    @MockitoBean
    private KafkaConsumerConfigData consumerConfigData;

    @MockitoBean
    private AvroToElasticModelTransformer transformer;

    @MockitoBean
    private ElasticIndexClient<TwitterIndexModel> indexClient;

    @Autowired
    private TwitterKafkaConsumer consumer;

    private final MessageListenerContainer listenerContainer = mock(MessageListenerContainer.class);

    private static TwitterAvroModel AVRO_MODEL;
    private static TwitterIndexModel INDEX_MODEL;

    @BeforeAll
    static void beforeAll() {
        AVRO_MODEL = TwitterAvroModel.newBuilder()
                .setId(1L)
                .setText("Test tweet")
                .setUserId(1L)
                .setCreatedAt(Instant.now().toEpochMilli())
                .build();

        INDEX_MODEL = TwitterIndexModel.builder().build();
    }

    @Test
    void onApplicationStartedKafkaListenerContainerStartedSuccessfullyTest() {
        String groupId = "twitter-group";

        when(consumerConfigData.getConsumerGroupId()).thenReturn(groupId);
        when(endpointRegistry.getListenerContainer(groupId)).thenReturn(listenerContainer);

        consumer.onApplicationStarted();

        InOrder inOrder = inOrder(adminClient, endpointRegistry, listenerContainer);
        inOrder.verify(adminClient).checkIfTopicsCreated();
        inOrder.verify(endpointRegistry).getListenerContainer(groupId);
        inOrder.verify(listenerContainer).start();
    }

    @Test
    void onApplicationStartedWhenKafkaListenerContainerThrewExceptionTest() {
        String errorMessage = "Kafka admin client threw exception during creating topics";

        doThrow(new RuntimeException(errorMessage))
                .when(adminClient).checkIfTopicsCreated();

        assertThatThrownBy(() -> consumer.onApplicationStarted())
                .isInstanceOf(RuntimeException.class)
                .hasMessage(errorMessage);

        verify(adminClient, times(1)).checkIfTopicsCreated();
        verify(endpointRegistry, never()).getListenerContainer(anyString());
        verifyNoInteractions(listenerContainer);
    }

    @Test
    void receiveAvroModelAndSentToElasticSuccessfullyTest() {
        List<TwitterAvroModel> messages = List.of(AVRO_MODEL);
        List<TwitterIndexModel> transformed = List.of(INDEX_MODEL);
        List<String> savedIds = List.of("document-id-1");

        when(transformer.getElasticModels(messages)).thenReturn(transformed);
        when(indexClient.save(transformed)).thenReturn(savedIds);

        consumer.receive(messages, List.of(1), List.of(1), List.of(1L));

        InOrder inOrder = inOrder(transformer, indexClient);
        inOrder.verify(transformer).getElasticModels(messages);
        inOrder.verify(indexClient).save(transformed);
    }

    @Test
    void receiveEmptyAvroModelAndSentToElasticSuccessfullyTest() {
        List<TwitterAvroModel> messages = Collections.emptyList();

        when(transformer.getElasticModels(messages)).thenReturn(Collections.emptyList());
        when(indexClient.save(Collections.emptyList())).thenReturn(Collections.emptyList());

        consumer.receive(messages, List.of(1), List.of(1), List.of(1L));

        verify(transformer).getElasticModels(messages);
        verify(indexClient).save(Collections.emptyList());
    }

    @Test
    void receiveAvroModelWhenTransformerThrewExceptionTest() {
        List<TwitterAvroModel> messages = List.of(AVRO_MODEL);
        String errorMessage = "Transformer is in illegal state";

        when(transformer.getElasticModels(anyList()))
                .thenThrow(new IllegalStateException(errorMessage));

        assertThatThrownBy(() ->
                consumer.receive(messages, List.of(1), List.of(0), List.of(1L)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage(errorMessage);

        verify(transformer).getElasticModels(messages);
        verify(indexClient, never()).save(anyList());
    }

    @Test
    void receiveAvroModelWhenElasticThrewExceptionTest() {
        List<TwitterAvroModel> messages = List.of(AVRO_MODEL);
        List<TwitterIndexModel> transformed = List.of(INDEX_MODEL);
        String errorMessage = "Elastic database threw exception";

        when(transformer.getElasticModels(messages)).thenReturn(transformed);
        when(indexClient.save(transformed))
                .thenThrow(new RuntimeException(errorMessage));

        assertThatThrownBy(() ->
                consumer.receive(messages, List.of(1), List.of(0), List.of(1L)))
                .isInstanceOf(RuntimeException.class)
                .hasMessage(errorMessage);

        verify(transformer).getElasticModels(messages);
        verify(indexClient).save(transformed);
    }

    @AfterEach
    void tearDown() {
        verifyNoMoreInteractions(adminClient, transformer, listenerContainer, indexClient);
    }
}