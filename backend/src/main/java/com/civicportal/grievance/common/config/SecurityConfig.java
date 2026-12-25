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
import org.springframework.security.web.SecurityFilterChain;

/**
 * Stateless API security (SRS FD-17).
 *
 * <p>Access tokens are short-lived JWTs sent as {@code Authorization: Bearer ...}. The refresh token lives only
 * in an HttpOnly cookie used by /auth/refresh and /auth/logout, which are protected by a custom-header and
 * origin check ({@code CsrfGuard}). Spring's session-based CSRF filter is disabled because the API keeps no
 * server session and no other endpoint authenticates from a cookie.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationConverter jwtConverter,
                                            ProblemResponseWriter problems) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET,
                    "/", "/index.html", "/assets/**", "/notification-worker.js", "/favicon.ico", "/vite.svg",
                    "/forgot-password", "/reset-password", "/admin/demo-mail", "/admin/notification-settings", "/admin/support", "/sessions", "/login", "/register", "/register/success", "/signed-out", "/notifications", "/profile",
                    "/officer/history", "/manager/reports", "/admin/reports", "/officer/sla", "/manager/sla", "/manager/escalations", "/admin/sla", "/admin/sla-monitor",
                    "/about", "/services", "/categories", "/how-it-works", "/contact", "/faq", "/privacy", "/terms",
                    "/complaints", "/complaints/*", "/officer/complaints", "/officer/complaints/*",
                    "/manager/complaints", "/manager/complaints/*", "/admin", "/admin/departments",
                    "/admin/staff", "/admin/accounts", "/admin/audit", "/admin/complaints", "/admin/complaints/*", "/admin/catalogue", "/admin/catalogue/categories",
                    "/admin/catalogue/subcategories", "/admin/catalogue/routing", "/admin/priority",
                    "/actuator/health", "/actuator/health/**",
                    "/api/v1/auth/password-reset/status", "/api/v1/system/info", "/api/v1/public/catalogue/categories",
                    "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers(HttpMethod.POST,
                    "/api/v1/auth/register", "/api/v1/auth/login",
                    "/api/v1/auth/refresh", "/api/v1/auth/logout", "/api/v1/auth/password-reset/request", "/api/v1/auth/password-reset/confirm").permitAll()
                .requestMatchers("/api/v1/admin/**").hasRole("SUPER_ADMIN")
                .anyRequest().authenticated())
            .oauth2ResourceServer(oauth -> oauth
                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter))
                .authenticationEntryPoint(problems::unauthorized)
                .accessDeniedHandler(problems::forbidden))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(problems::unauthorized)
                .accessDeniedHandler(problems::forbidden));
        return http.build();
    }

    /** Validate live account status and session generation; legacy tokens use generation zero. */
    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter(com.civicportal.grievance.identity.repository.UserRepository users, com.civicportal.grievance.identity.repository.RefreshTokenRepository tokens) {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            java.util.UUID id;
            try { id=java.util.UUID.fromString(jwt.getSubject()); }
            catch(RuntimeException ex){ throw invalidAccountToken(); }
            var account=users.activeSession(id).orElseThrow(SecurityConfig::invalidAccountToken);
            Object claim=jwt.getClaim("sv");
            long session=claim instanceof Number n?n.longValue():0L;
            if(session!=account.version())throw invalidAccountToken();
            java.util.UUID family;
            try{family=java.util.UUID.fromString(jwt.getClaimAsString("sid"));}
            catch(RuntimeException ex){throw invalidAccountToken();}
            if(!tokens.activeFamily(id,family,session))throw invalidAccountToken();
            var roles=jwt.getClaimAsStringList("roles");
            if(roles==null)throw invalidAccountToken();
            var current=account.roles();
            return roles.stream().filter(current::contains)
                .map(role->(org.springframework.security.core.GrantedAuthority)new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_"+role))
                .toList();
        });
        return converter;
    }
    private static org.springframework.security.oauth2.core.OAuth2AuthenticationException invalidAccountToken(){
        return new org.springframework.security.oauth2.core.OAuth2AuthenticationException(
            new org.springframework.security.oauth2.core.OAuth2Error("invalid_token","Account session is no longer valid.",null));
    }

    /** BCrypt (cost 10) per the FR-01 clarifications. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }
}
