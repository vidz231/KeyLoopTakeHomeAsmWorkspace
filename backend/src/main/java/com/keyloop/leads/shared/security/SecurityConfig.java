package com.keyloop.leads.shared.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.keyloop.leads.shared.error.ApiError;
import com.keyloop.leads.shared.logging.CidLogContext;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final String[] OPENAPI_ENDPOINTS = {
        "/swagger-ui.html",
        "/swagger-ui/**",
        "/v3/api-docs",
        "/v3/api-docs/**",
        "/v3/api-docs.yaml"
    };

    @Bean
    @Order(1)
    public SecurityFilterChain securityFilterChain(
        HttpSecurity http,
        ObjectMapper objectMapper,
        Environment environment,
        LocalDevAuthTokenParser localDevAuthTokenParser
    ) throws Exception {
        http
            .cors(cors -> {})
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(requests -> {
                requests
                    .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                    .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll();
                if (!isProdProfile(environment)) {
                    requests.requestMatchers(OPENAPI_ENDPOINTS).permitAll();
                }
                requests.anyRequest().authenticated();
            })
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((request, response, exception) -> writeError(
                    objectMapper,
                    response,
                    request.getRequestURI(),
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required"
                ))
                .accessDeniedHandler((request, response, exception) -> writeError(
                    objectMapper,
                    response,
                    request.getRequestURI(),
                    HttpStatus.FORBIDDEN,
                    "Access denied"
                ))
            )
            .addFilterBefore(
                new LocalDevAuthenticationFilter(localDevAuthTokenParser),
                UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(Environment environment) {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(allowedOrigins(environment));
        configuration.setAllowedMethods(List.of("GET", "POST", "PATCH", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setExposedHeaders(List.of("X-Request-Id"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    private List<String> allowedOrigins(Environment environment) {
        String configuredOrigins = environment.getProperty("keyloop.cors.allowed-origins", "http://localhost:5173");
        return Arrays.stream(configuredOrigins.split(","))
            .map(String::trim)
            .filter(origin -> !origin.isBlank())
            .toList();
    }

    private boolean isProdProfile(Environment environment) {
        return Arrays.asList(environment.getActiveProfiles()).contains("prod");
    }

    private void writeError(
        ObjectMapper objectMapper,
        HttpServletResponse response,
        String path,
        HttpStatus status,
        String message
    ) throws java.io.IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(
            response.getOutputStream(),
            new ApiError(Instant.now(), status.value(), status.getReasonPhrase(), message, path, CidLogContext.currentRequestId())
        );
    }
}
