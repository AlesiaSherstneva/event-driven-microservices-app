package com.microservices.security;

import com.microservices.config.ElasticQueryServiceConfigData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.mockito.Mockito.when;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = AudienceValidator.class)
class AudienceValidatorTest {
    private static final String CUSTOM_AUDIENCE = "elastic-query-service";

    @MockitoBean
    private ElasticQueryServiceConfigData configData;

    @Autowired
    private AudienceValidator audienceValidator;

    @BeforeEach
    void setUp() {
        when(configData.getCustomAudience()).thenReturn(CUSTOM_AUDIENCE);
    }

    @Test
    void validateJwtTokenSuccessfullyTest() {
        Jwt jwt = jwtWithAudience(List.of(CUSTOM_AUDIENCE));

        OAuth2TokenValidatorResult validatorResult = audienceValidator.validate(jwt);

        assertThat(validatorResult.hasErrors()).isFalse();
    }

    @Test
    void validateJwtTokenWithMultipleAudiencesWhenOneMatchesTest() {
        Jwt jwt = jwtWithAudience(List.of("other-audience", "another-audience", CUSTOM_AUDIENCE));

        OAuth2TokenValidatorResult validatorResult = audienceValidator.validate(jwt);

        assertThat(validatorResult.hasErrors()).isFalse();
    }

    @Test
    void validateJwtTokenWhenAudienceDoesNotMatchTest() {
        Jwt jwt = jwtWithAudience(List.of("other-audience"));

        OAuth2TokenValidatorResult validatorResult = audienceValidator.validate(jwt);

        assertAll(
                () -> assertThat(validatorResult.hasErrors()).isTrue(),
                () -> assertThat(validatorResult.getErrors())
                        .singleElement().satisfies(error -> {
                            assertThat(error.getErrorCode()).isEqualTo("Invalid token");
                            assertThat(error.getDescription()).contains(CUSTOM_AUDIENCE);
                        })
        );
    }

    @Test
    void validateJwtTokenWhenAudienceIsEmptyTest() {
        Jwt jwt = jwtWithAudience(List.of());

        OAuth2TokenValidatorResult validatorResult = audienceValidator.validate(jwt);

        assertAll(
                () -> assertThat(validatorResult.hasErrors()).isTrue(),
                () -> assertThat(validatorResult.getErrors())
                        .singleElement().satisfies(error -> {
                            assertThat(error.getErrorCode()).isEqualTo("Invalid token");
                            assertThat(error.getDescription()).contains(CUSTOM_AUDIENCE);
                        })
        );
    }

    private Jwt jwtWithAudience(List<String> audience) {
        return Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("aud", audience)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build();
    }
}