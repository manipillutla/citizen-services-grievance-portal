
package com.civicportal.grievance.common.config;

import com.civicportal.grievance.common.web.ProblemResponseWriter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Stateless API security (SRS FD-17).
 *
 * <p>Access tokens are short-lived JWTs sent as {@code Authorization: Bearer ...}.
 * The refresh token lives only in an HttpOnly cookie used by /auth/refresh and
 * /auth/logout, which are protected by a custom-header and origin check
 * ({@code CsrfGuard}). Spring's session-based CSRF filter is disabled because
 * the API keeps no server session and no other endpoint authenticates from a cookie.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtConverter,
            ProblemResponseWriter problems) throws Exception {

        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(sm ->
                sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth

                // Public frontend pages and static resources
                .requestMatchers(HttpMethod.GET,
                    "/",
                    "/index.html",
                    "/assets/**",
                    "/favicon.ico",
                    "/vite.svg",
                    "/login",
                    "/register",
                    "/register/success",
                    "/signed-out",
                    "/admin",
                    "/admin/departments",
                    "/admin/catalogue",
                    "/admin/catalogue/categories",
                    "/admin/catalogue/subcategories"
                ).permitAll()

                // Public health and documentation endpoints
                .requestMatchers(HttpMethod.GET,
                    "/actuator/health",
                    "/actuator/health/**",
                    "/api/v1/system/info",
                    "/v3/api-docs/**",
                    "/swagger-ui/**",
                    "/swagger-ui.html"
                ).permitAll()

                // Public authentication endpoints
                .requestMatchers(HttpMethod.POST,
                    "/api/v1/auth/register",
                    "/api/v1/auth/login",
                    "/api/v1/auth/refresh",
                    "/api/v1/auth/logout"
                ).permitAll()

                // Admin APIs remain protected
                .requestMatchers("/api/v1/admin/**")
                    .hasRole("SUPER_ADMIN")

                // All remaining endpoints require authentication
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth -> oauth
                .jwt(jwt ->
                    jwt.jwtAuthenticationConverter(jwtConverter))
                .authenticationEntryPoint(problems::unauthorized)
                .accessDeniedHandler(problems::forbidden))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(problems::unauthorized)
                .accessDeniedHandler(problems::forbidden));

        return http.build();
    }

    /** Maps the "roles" claim to authorities such as ROLE_CITIZEN. */
    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities =
            new JwtGrantedAuthoritiesConverter();

        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter =
            new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    /** BCrypt (cost 10) per the FR-01 clarifications. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }
}
