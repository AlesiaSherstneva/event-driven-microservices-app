package com.microservices.api;

import com.microservices.common.model.ElasticQueryServiceResponseModel;
import com.microservices.config.WebSecurityConfig;
import com.microservices.security.PermissionType;
import com.microservices.security.QueryServicePermissionEvaluator;
import com.microservices.security.TwitterQueryUserDetailsService;
import com.microservices.security.WithMockTwitterQueryUser;
import com.microservices.service.ElasticQueryService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.resource.OAuth2ResourceServerProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ElasticDocumentController.class)
@Import({WebSecurityConfig.class, QueryServicePermissionEvaluator.class})
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "spring.cloud.config.enabled=false",
        "spring.config.import="
})
class ElasticDocumentControllerTest {
    @MockitoBean
    private ElasticQueryService queryService;

    @MockitoBean
    private TwitterQueryUserDetailsService userDetailsService;

    @MockitoBean
    private OAuth2ResourceServerProperties properties;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private OAuth2AuthorizedClientService authorizedClientService;

    @Autowired
    private MockMvc mockMvc;

    private static ElasticQueryServiceResponseModel response;

    private static final String BASE_URI = "/documents";
    private static final String TWEET_ID = "doc-1";
    private static final long USER_ID = 1L;
    private static final String TWEET = "Test tweet";

    @BeforeAll
    static void beforeAll() {
        response = ElasticQueryServiceResponseModel.builder()
                .id(TWEET_ID)
                .userId(USER_ID)
                .text(TWEET)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    @WithMockTwitterQueryUser(documentIds = {TWEET_ID}, permission = PermissionType.READ)
    void getAllDocumentsAsUserSuccessfullyTest() throws Exception {
        when(queryService.getAllDocuments()).thenReturn(List.of(response));

        mockMvc.perform(get(BASE_URI))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].id").value(TWEET_ID),
                        jsonPath("$[0].userId").value(USER_ID),
                        jsonPath("$[0].text").value(TWEET)
                );
    }

    @Test
    @WithMockTwitterQueryUser(roles = "APP_SUPER_USER_ROLE")
    void getAllDocumentsAsSuperUserSuccessfullyTest() throws Exception {
        when(queryService.getAllDocuments()).thenReturn(List.of(response));

        mockMvc.perform(get(BASE_URI))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].id").value(TWEET_ID),
                        jsonPath("$[0].userId").value(USER_ID),
                        jsonPath("$[0].text").value(TWEET)
                );
    }

    @Test
    void getAllDocumentsWhenUserIsUnauthorizedTest() throws Exception {
        mockMvc.perform(get(BASE_URI))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockTwitterQueryUser
    void getAllDocumentsWhenUserDoesntHaveRequiredPermissionTest() throws Exception {
        when(queryService.getAllDocuments()).thenReturn(List.of(response));

        mockMvc.perform(get(BASE_URI))
                .andExpect(status().isForbidden());
    }


}