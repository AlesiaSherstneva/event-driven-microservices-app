package com.microservices.api;

import com.microservices.service.ElasticQueryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(ElasticDocumentController.class)
@ActiveProfiles("test")
class ElasticDocumentControllerTest {
    @MockitoBean
    private ElasticQueryService queryService;

    @Autowired
    private ElasticDocumentController controller;
}