package com.microservices.security;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;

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

    @Test
    void checkPermissionWhenUserIsSuperUserWithoutAuthPermissionsTest() {
        Authentication authentication = authenticationWithPermissions(Map.of());

        when(httpServletRequest.isUserInRole(SUPER_USER_ROLE)).thenReturn(true);

        boolean result = evaluator.hasPermission(authentication, null, "READ");

        assertThat(result).isTrue();
    }

    private Authentication authenticationWithPermissions(Map<String, PermissionType> permissions) {
        TwitterQueryUser user = TwitterQueryUser.builder()
                .username("Test User")
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_APP_USER_ROLE")))
                .permissions(permissions)
                .build();
        return new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
    }
}