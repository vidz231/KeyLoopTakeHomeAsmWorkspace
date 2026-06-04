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
import org.slf4j.spi.LoggingEventBuilder;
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
        MDC.put(TraceIdConstants.REQUEST_ID_MDC_KEY, requestId);
        response.setHeader(TraceIdConstants.TRACE_ID_HEADER, requestId);
        try {
            requestEventLogger(request, requestId, "start")
                .log("wide_event");
            filterChain.doFilter(request, response);
        } finally {
            long durationMs = System.currentTimeMillis() - startedAt;
            requestEventLogger(request, requestId, "end")
                .addKeyValue("status_code", response.getStatus())
                .addKeyValue("duration_ms", durationMs)
                .log("wide_event");
            MDC.remove(TraceIdConstants.REQUEST_ID_MDC_KEY);
            MDC.remove(TraceIdConstants.TRACE_ID_MDC_KEY);
        }
    }

    private LoggingEventBuilder requestEventLogger(HttpServletRequest request, String requestId, String phase) {
        return log.atInfo()
            .addKeyValue("event", "wide_event")
            .addKeyValue("phase", phase)
            .addKeyValue("timestamp", Instant.now())
            .addKeyValue("method", request.getMethod())
            .addKeyValue("path", request.getRequestURI())
            .addKeyValue("query", LogRedactor.sanitizeQuery(request.getQueryString()))
            .addKeyValue("service", serviceName())
            .addKeyValue("env", activeEnvironment())
            .addKeyValue("version", serviceVersion());
    }

    private String serviceName() {
        return environment.getProperty(
            "DD_SERVICE",
            environment.getProperty("spring.application.name", "keyloop-lead-management-api")
        );
    }

    private String activeEnvironment() {
        String datadogEnvironment = environment.getProperty("DD_ENV");
        if (datadogEnvironment != null && !datadogEnvironment.isBlank()) {
            return datadogEnvironment;
        }
        String activeProfiles = String.join(",", environment.getActiveProfiles());
        return activeProfiles.isBlank() ? "local" : activeProfiles;
    }

    private String serviceVersion() {
        return environment.getProperty("DD_VERSION", "0.0.1-snapshot");
    }
}
