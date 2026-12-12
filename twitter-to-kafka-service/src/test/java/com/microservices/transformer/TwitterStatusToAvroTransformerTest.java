package com.microservices.transformer;

import com.microservices.avro.model.TwitterAvroModel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import twitter4j.Status;
import twitter4j.User;

import java.time.Instant;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.mockito.Mockito.when;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = TwitterStatusToAvroTransformer.class)
class TwitterStatusToAvroTransformerTest {
    @MockitoBean
    private User user;

    @MockitoBean
    private Status status;

    @Autowired
    private TwitterStatusToAvroTransformer transformer;

    private static final long userId = 111L, tweetId = 222L;
    private static final String text = "test tweet";
    private static final Date createdAt = Date.from(Instant.now());

    @Test
    void transformStatusToAvroModelSuccessfullyTest() {
        when(user.getId()).thenReturn(userId);
        when(status.getId()).thenReturn(tweetId);
        when(status.getText()).thenReturn(text);
        when(status.getCreatedAt()).thenReturn(createdAt);

        when(status.getUser()).thenReturn(user);

        TwitterAvroModel avroModel = transformer.getTwitterAvroModelFromStatus(status);

        assertAll(
                () -> assertThat(avroModel.getId()).isEqualTo(tweetId),
                () -> assertThat(avroModel.getUserId()).isEqualTo(userId),
                () -> assertThat(avroModel.getText()).isEqualTo(text),
                () -> assertThat(avroModel.getCreatedAt()).isEqualTo(createdAt.getTime())
        );
    }

    @Test
    void transformStatusToAvroModelWhenUserIsNullTest() {
        when(user.getId()).thenReturn(userId);
        when(status.getId()).thenReturn(tweetId);
        when(status.getText()).thenReturn(text);
        when(status.getCreatedAt()).thenReturn(createdAt);

        when(status.getUser()).thenReturn(null);

        assertThatThrownBy(() -> transformer.getTwitterAvroModelFromStatus(status))
                .isInstanceOf(NullPointerException.class);
    }
}