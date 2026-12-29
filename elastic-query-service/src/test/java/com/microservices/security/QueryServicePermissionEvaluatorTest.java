package com.microservices.security;

import com.microservices.common.model.ElasticQueryServiceRequestModel;
import com.microservices.common.model.ElasticQueryServiceResponseModel;
import com.microservices.model.ElasticQueryServiceAnalyticsResponseModel;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = QueryServicePermissionEvaluator.class)
class QueryServicePermissionEvaluatorTest {
    @MockitoBean
    private HttpServletRequest httpServletRequest;

    @Autowired
    private QueryServicePermissionEvaluator evaluator;

    private static final String SUPER_USER_ROLE = "APP_SUPER_USER_ROLE";
    private static final String DOC_ID = "doc-1";
    private static final String TEXT = "text";
    private static final String READ_PERMISSION = "READ";

    @Test
    void checkPermissionWhenUserIsSuperAndTargetDomainDoesNotExistTest() {
        Authentication authentication = authenticationWithPermissions(Map.of());

        when(httpServletRequest.isUserInRole(SUPER_USER_ROLE)).thenReturn(true);

        boolean checkResult = evaluator.hasPermission(authentication, null, READ_PERMISSION);

        assertThat(checkResult).isTrue();
    }

    @Test
    void checkPermissionWhenUserIsNotSuperAndTargetDomainDoesNotExistTest() {
        Authentication authentication = authenticationWithPermissions(Map.of());

        when(httpServletRequest.isUserInRole(SUPER_USER_ROLE)).thenReturn(false);

        boolean checkResult = evaluator.hasPermission(authentication, null, READ_PERMISSION);

        assertThat(checkResult).isTrue();
    }

    @Test
    void checkPermissionWhenUserIsNotSuperAndHasPermissionForTargetDomainTest() {
        ElasticQueryServiceRequestModel request = ElasticQueryServiceRequestModel.builder()
                .id(DOC_ID)
                .text(TEXT)
                .build();
        Authentication authentication = authenticationWithPermissions(Map.of(DOC_ID, PermissionType.READ));

        when(httpServletRequest.isUserInRole(SUPER_USER_ROLE)).thenReturn(false);

        boolean checkResult = evaluator.hasPermission(authentication, request, "READ");

        assertThat(checkResult).isTrue();
    }

    @Test
    void checkPermissionWhenUserIsNotSuperAndDoesNotHavePermissionForTargetDomainTest() {
        ElasticQueryServiceRequestModel request = ElasticQueryServiceRequestModel.builder()
                .id(DOC_ID)
                .text(TEXT)
                .build();
        Authentication authentication = authenticationWithPermissions(Map.of());

        when(httpServletRequest.isUserInRole(SUPER_USER_ROLE)).thenReturn(false);

        boolean checkResult = evaluator.hasPermission(authentication, request, "READ");

        assertThat(checkResult).isFalse();
    }

    @Test
    void checkPermissionWhenUserIsNotSuperAndHasPermissionForAnalyticsResponseEntityTest() {
        ElasticQueryServiceAnalyticsResponseModel analyticsResponseModel =
                ElasticQueryServiceAnalyticsResponseModel.builder()
                        .queryResponseModels(List.of(createResponseModel(DOC_ID)))
                        .wordCount(235L)
                        .build();
        Authentication authentication = authenticationWithPermissions(Map.of(DOC_ID, PermissionType.READ));

        when(httpServletRequest.isUserInRole(SUPER_USER_ROLE)).thenReturn(false);

        boolean checkResult = evaluator.hasPermission(
                authentication, ResponseEntity.ok(analyticsResponseModel), READ_PERMISSION
        );

        assertThat(checkResult).isTrue();
    }

    private Authentication authenticationWithPermissions(Map<String, PermissionType> permissions) {
        TwitterQueryUser user = TwitterQueryUser.builder()
                .username("Test User")
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_APP_USER_ROLE")))
                .permissions(permissions)
                .build();
        return new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
    }

    private ElasticQueryServiceResponseModel createResponseModel(String id) {
        return ElasticQueryServiceResponseModel.builder()
                .id(id)
                .userId(1L)
                .text(TEXT)
                .createdAt(LocalDateTime.now())
                .build();
    }
}