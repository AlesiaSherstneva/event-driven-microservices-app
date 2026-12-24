package com.microservices.model.assembler;

import com.microservices.common.model.ElasticQueryServiceResponseModel;
import com.microservices.common.transformer.ElasticToResponseModelTransformer;
import com.microservices.elastic.model.impl.TwitterIndexModel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.Link;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {
        ElasticQueryServiceResponseModelAssembler.class,
        ElasticToResponseModelTransformer.class
})
class ElasticQueryServiceResponseModelAssemblerTest {
    @Autowired
    private ElasticQueryServiceResponseModelAssembler assembler;

    @BeforeEach
    void setUp() {
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(new MockHttpServletRequest())
        );
    }

    @Test
    void assembleIndexModelToResponseModelTest() {
        TwitterIndexModel indexModel = TwitterIndexModel.builder()
                .id("doc-1")
                .userId(1L)
                .text("Test tweet")
                .createdAt(LocalDateTime.now())
                .build();

        ElasticQueryServiceResponseModel responseModel = assembler.toModel(indexModel);

        checkAssemblingResult(indexModel, responseModel);
    }

    private void checkAssemblingResult(TwitterIndexModel indexModel, ElasticQueryServiceResponseModel responseModel) {
        assertAll(
                () -> assertThat(responseModel.getId()).isEqualTo(indexModel.getId()),
                () -> assertThat(responseModel.getUserId()).isEqualTo(indexModel.getUserId()),
                () -> assertThat(responseModel.getText()).isEqualTo(indexModel.getText()),
                () -> assertThat(responseModel.getCreatedAt()).isEqualTo(indexModel.getCreatedAt())
        );

        assertAll(
                () -> assertThat(responseModel.getLinks()).hasSize(2),
                () -> assertThat(responseModel.getLink("self")).isPresent()
                        .get()
                        .extracting(Link::getHref)
                        .asString()
                        .endsWith("/documents/" + indexModel.getId()),
                () -> assertThat(responseModel.getLink("documents")).isPresent()
                        .get()
                        .extracting(Link::getHref)
                        .asString()
                        .endsWith("/documents")
        );
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }
}