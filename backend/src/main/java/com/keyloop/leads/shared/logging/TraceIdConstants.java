package com.keyloop.leads.shared.logging;

public final class TraceIdConstants {

    public static final String TRACE_ID_HEADER = "X-Request-Id";
    public static final String TRACE_ID_MDC_KEY = "traceId";
    public static final String REQUEST_ID_MDC_KEY = "request_id";

    private TraceIdConstants() {
    }
}
