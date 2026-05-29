package com.keyloop.leads.shared.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger("RequestWideEvent");

    private final Environment environment;

    public RequestLoggingFilter(Environment environment) {
        this.environment = environment;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String requestId = request.getHeader(TraceIdConstants.TRACE_ID_HEADER);
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString();
        }

        long startedAt = System.currentTimeMillis();
        MDC.put(TraceIdConstants.TRACE_ID_MDC_KEY, requestId);
        response.setHeader(TraceIdConstants.TRACE_ID_HEADER, requestId);
        try {
            log.info(
                "wide_event phase=start timestamp={} method={} path={} query={} request_id={} service={} env={}",
                Instant.now(),
                request.getMethod(),
                request.getRequestURI(),
                LogRedactor.sanitizeQuery(request.getQueryString()),
                requestId,
                serviceName(),
                activeEnvironment()
            );
            filterChain.doFilter(request, response);
        } finally {
            long durationMs = System.currentTimeMillis() - startedAt;
            log.info(
                "wide_event phase=end timestamp={} method={} path={} query={} status_code={} duration_ms={} request_id={} service={} env={}",
                Instant.now(),
                request.getMethod(),
                request.getRequestURI(),
                LogRedactor.sanitizeQuery(request.getQueryString()),
                response.getStatus(),
                durationMs,
                requestId,
                serviceName(),
                activeEnvironment()
            );
            MDC.remove(TraceIdConstants.TRACE_ID_MDC_KEY);
        }
    }

    private String serviceName() {
        return environment.getProperty("spring.application.name", "keyloop-lead-management");
    }

    private String activeEnvironment() {
        return String.join(",", environment.getActiveProfiles());
    }
}
