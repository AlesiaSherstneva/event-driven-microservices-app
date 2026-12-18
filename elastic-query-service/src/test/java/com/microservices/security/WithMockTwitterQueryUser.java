package com.microservices.security;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.support.WithSecurityContext;
import org.springframework.security.test.context.support.WithSecurityContextFactory;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Retention(RetentionPolicy.RUNTIME)
@WithSecurityContext(factory = WithMockTwitterQueryUser.Factory.class)
public @interface WithMockTwitterQueryUser {
    String username() default "Test User";
    String[] roles() default {"APP_USER_ROLE"};
    String[] documentIds() default {};
    PermissionType permission() default PermissionType.READ;

    class Factory implements WithSecurityContextFactory<WithMockTwitterQueryUser> {
        @Override
        public SecurityContext createSecurityContext(WithMockTwitterQueryUser annotation) {
            Map<String, PermissionType> permissions = Arrays.stream(annotation.documentIds())
                    .collect(Collectors.toMap(id -> id, id -> annotation.permission()));

            TwitterQueryUser user = TwitterQueryUser.builder()
                    .username(annotation.username())
                    .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + annotation.roles()[0])))
                    .permissions(permissions)
                    .build();

            Authentication authentication = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);

            return context;
        }
    }
}