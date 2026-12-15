package com.microservices.transformer;

import com.microservices.avro.model.TwitterAvroModel;
import com.microservices.elastic.model.impl.TwitterIndexModel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = AvroToElasticModelTransformer.class)
class AvroToElasticModelTransformerTest {
    @Autowired
    private AvroToElasticModelTransformer transformer;

    @Test
    void getSingleElasticModelFromAvroModelSuccessfullyTest() {
        TwitterAvroModel avroModel = TwitterAvroModel.newBuilder()
                .setId(42L)
                .setUserId(7L)
                .setText("Test tweet")
                .setCreatedAt(Instant.now().toEpochMilli())
                .build();

        List<TwitterIndexModel> indexModels = transformer.getElasticModels(List.of(avroModel));

        assertThat(indexModels).hasSize(1);
        checkTransformingResult(avroModel, indexModels.get(0));
    }

    @Test
    void getMultipleElasticModelsFromAvroModelsSuccessfullyTest() {
        TwitterAvroModel firstAvroModel = TwitterAvroModel.newBuilder()
                .setId(1L)
                .setUserId(10L)
                .setText("First test tweet")
                .setCreatedAt(Instant.now().minus(10, ChronoUnit.DAYS).toEpochMilli())
                .build();
        TwitterAvroModel secondAvroModel = TwitterAvroModel.newBuilder()
                .setId(2L)
                .setUserId(20L)
                .setText("Second test tweet")
                .setCreatedAt(Instant.now().minus(5, ChronoUnit.HOURS).toEpochMilli())
                .build();
        List<TwitterAvroModel> avroModels = List.of(firstAvroModel, secondAvroModel);

        List<TwitterIndexModel> indexModels = transformer.getElasticModels(avroModels);

        assertThat(indexModels).hasSize(2);

        for (int i = 0; i < indexModels.size(); i++) {
            checkTransformingResult(avroModels.get(i), indexModels.get(i));
        }
    }

    private void checkTransformingResult(TwitterAvroModel avroModel,
                                         TwitterIndexModel indexModel) {
        assertAll(
                () -> assertThat(indexModel.getId()).isEqualTo(String.valueOf(avroModel.getId())),
                () -> assertThat(indexModel.getUserId()).isEqualTo(avroModel.getUserId()),
                () -> assertThat(indexModel.getText()).isEqualTo(avroModel.getText()),
                () -> assertThat(indexModel.getCreatedAt()).isEqualTo(
                        LocalDateTime.ofInstant(Instant.ofEpochMilli(avroModel.getCreatedAt()), ZoneId.systemDefault())
                )
        );
    }

    @Test
    void getEmptyListElasticModelsFromEmptyListAvroModelsSuccessfullyTest() {
        List<TwitterIndexModel> result = transformer.getElasticModels(Collections.emptyList());

        assertThat(result).isEmpty();
    }

    @Test
    void getSingeElasticModelWhenAvroModelIsNullTest() {
        assertThatThrownBy(() ->
                transformer.getElasticModels(Collections.singletonList(null)))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    @SuppressWarnings("ConstantConditions")
    void getElasticModelsWhenAvroModelsListIsNullTest() {
        assertThatThrownBy(() ->
                transformer.getElasticModels(null))
                .isInstanceOf(NullPointerException.class);
    }
}