package com.microservices.listener;

import com.microservices.avro.model.TwitterAvroModel;
import com.microservices.config.KafkaConfigData;
import com.microservices.service.KafkaProducer;
import com.microservices.transformer.TwitterStatusToAvroTransformer;
import io.micrometer.observation.tck.TestObservationRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import twitter4j.Status;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TwitterKafkaStatusListenerTest {
    @Mock
    private KafkaConfigData kafkaConfigData;

    @Mock
    private KafkaProducer<Long, TwitterAvroModel> kafkaProducer;

    @Mock
    private TwitterStatusToAvroTransformer transformer;

    @Mock
    private Status status;

    private TestObservationRegistry observationRegistry;
    private TwitterKafkaStatusListener listener;

    private static final String TOPIC = "twitter-topic";
    private static final long USER_ID = 1L;
    private static final TwitterAvroModel AVRO_MODEL = TwitterAvroModel.newBuilder()
            .setId(1L)
            .setUserId(USER_ID)
            .setText("test tweet")
            .setCreatedAt(Instant.now().toEpochMilli())
            .build();

    @BeforeEach
    void setUp() {
        observationRegistry = TestObservationRegistry.create();
        listener = new TwitterKafkaStatusListener(kafkaConfigData, kafkaProducer, transformer, observationRegistry);
    }

    @Test
    void transformStatusAndSendAvroModelSuccessfullyTest() {
        when(kafkaConfigData.getTopicName()).thenReturn(TOPIC);
        when(transformer.getTwitterAvroModelFromStatus(status)).thenReturn(AVRO_MODEL);

        listener.onStatus(status);

        assertThat(observationRegistry).hasObservationWithNameEqualTo("twitter.status.received");

        verify(transformer).getTwitterAvroModelFromStatus(status);
        verify(kafkaProducer).send(TOPIC, USER_ID, AVRO_MODEL);
    }

    @Test
    void transformStatusWhenTransformerFailedTest() {
        RuntimeException exception = new IllegalStateException("Invalid status");

        when(kafkaConfigData.getTopicName()).thenReturn(TOPIC);
        when(transformer.getTwitterAvroModelFromStatus(status)).thenThrow(exception);

        assertThatThrownBy(() -> listener.onStatus(status))
                .isSameAs(exception);

        verifyNoInteractions(kafkaProducer);
    }

    @AfterEach
    void tearDown() {
        verifyNoMoreInteractions(kafkaProducer, transformer);
    }
}