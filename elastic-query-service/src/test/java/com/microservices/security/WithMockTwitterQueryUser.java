package com.microservices.security;

import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.test.context.support.WithSecurityContext;
import org.springframework.security.test.context.support.WithSecurityContextFactory;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
@WithSecurityContext(factory = WithMockTwitterQueryUser.Factory.class)
public @interface WithMockTwitterQueryUser {
    String username() default "Test User";
    String[] roles() default {"APP_USER_ROLE"};
    String[] permissions() default {};

    class Factory implements WithSecurityContextFactory<WithMockTwitterQueryUser> {
        @Override
        public SecurityContext createSecurityContext(WithMockTwitterQueryUser annotation) {
            return null;
        }
    }
}