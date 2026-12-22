package com.microservices.api;

import com.microservices.common.model.ElasticQueryServiceResponseModel;
import com.microservices.config.WebSecurityConfig;
import com.microservices.model.ElasticQueryServiceAnalyticsResponseModel;
import com.microservices.security.PermissionType;
import com.microservices.security.QueryServicePermissionEvaluator;
import com.microservices.security.TwitterQueryUserDetailsService;
import com.microservices.security.WithMockTwitterQueryUser;
import com.microservices.service.ElasticQueryService;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.resource.OAuth2ResourceServerProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

    private static ElasticQueryServiceResponseModel queryResponseModel;
    private static ElasticQueryServiceAnalyticsResponseModel analyticsResponseModel;
    private static OAuth2AuthorizedClient authorizedClient;

    private static final String BASE_URI = "/documents";
    private static final String TWEET_ID = "doc-1";
    private static final long USER_ID = 1L;
    private static final String TWEET = "Test tweet";
    private static final long WORD_COUNT = 25L;
    private static final String QUERY_TEXT = "Query text";
    private static final String ACCESS_TOKEN = "Bearer access token";
    private static final String AUTHORIZED_CLIENT = "keycloak";
    private static final String PRINCIPAL = "Test User";

    @BeforeAll
    static void beforeAll() {
        queryResponseModel = ElasticQueryServiceResponseModel.builder()
                .id(TWEET_ID)
                .userId(USER_ID)
                .text(TWEET)
                .createdAt(LocalDateTime.now())
                .build();

        analyticsResponseModel = ElasticQueryServiceAnalyticsResponseModel.builder()
                .queryResponseModels(List.of(queryResponseModel))
                .wordCount(WORD_COUNT)
                .build();

        authorizedClient = new OAuth2AuthorizedClient(
                ClientRegistration.withRegistrationId(AUTHORIZED_CLIENT)
                        .clientId("client")
                        .clientSecret("secret")
                        .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                        .tokenUri("http://localhost/token")
                        .build(),
                PRINCIPAL,
                new OAuth2AccessToken(
                        OAuth2AccessToken.TokenType.BEARER,
                        ACCESS_TOKEN,
                        Instant.now(),
                        Instant.now().plusSeconds(60)));
    }

    @Test
    @WithMockTwitterQueryUser(roles = "APP_SUPER_USER_ROLE")
    void getAllDocumentsAsSuperUserSuccessfullyTest() throws Exception {
        when(queryService.getAllDocuments()).thenReturn(List.of(queryResponseModel));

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
    @WithMockTwitterQueryUser(documentIds = {TWEET_ID}, permission = PermissionType.READ)
    void getAllDocumentsAsUserWithPermissionSuccessfullyTest() throws Exception {
        when(queryService.getAllDocuments()).thenReturn(List.of(queryResponseModel));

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
        when(queryService.getAllDocuments()).thenReturn(List.of(queryResponseModel));

        mockMvc.perform(get(BASE_URI))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockTwitterQueryUser(roles = "APP_SUPER_USER_ROLE")
    void getDocumentByIdAsSuperUserSuccessfullyTest() throws Exception {
        when(queryService.getDocumentById(TWEET_ID)).thenReturn(queryResponseModel);

        mockMvc.perform(get("%s/{id}".formatted(BASE_URI), TWEET_ID))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.id").value(TWEET_ID),
                        jsonPath("$.userId").value(USER_ID),
                        jsonPath("$.text").value(TWEET)
                );
    }

    @Test
    @WithMockTwitterQueryUser(documentIds = {TWEET_ID}, permission = PermissionType.READ)
    void getDocumentByIdAsUserWithPermissionSuccessfullyTest() throws Exception {
        when(queryService.getDocumentById(TWEET_ID)).thenReturn(queryResponseModel);

        mockMvc.perform(get("%s/{id}".formatted(BASE_URI), TWEET_ID))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.id").value(TWEET_ID),
                        jsonPath("$.userId").value(USER_ID),
                        jsonPath("$.text").value(TWEET)
                );
    }

    @Test
    void getDocumentByIdWhenUnauthorizedReturns401() throws Exception {
        mockMvc.perform(get("%s/{id}".formatted(BASE_URI), TWEET_ID))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockTwitterQueryUser
    void getDocumentByIdWithoutPermissionReturns403() throws Exception {
        mockMvc.perform(get("%s/{id}".formatted(BASE_URI), TWEET_ID))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockTwitterQueryUser(roles = "APP_SUPER_USER_ROLE")
    void getDocumentByTextAsSuperUserSuccessfullyTest() throws Exception {
        when(queryService.getDocumentByText(QUERY_TEXT, ACCESS_TOKEN)).thenReturn(analyticsResponseModel);
        when(authorizedClientService.loadAuthorizedClient(AUTHORIZED_CLIENT, PRINCIPAL)).thenReturn(authorizedClient);

        mockMvc.perform(post("%s/by-text".formatted(BASE_URI))
                        .contentType("application/json")
                        .content(new JSONObject().put("text", QUERY_TEXT).toString()))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.wordCount").value(1),
                        jsonPath("$.queryResponseModels[0].id").value(TWEET_ID)
                );
    }
}