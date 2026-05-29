package com.keyloop.leads.shared.logging;

import org.slf4j.MDC;

public final class CidLogContext {

    public static final String NO_REQUEST_ID = "none";

    private CidLogContext() {
    }

    public static String currentRequestId() {
        String traceId = MDC.get(TraceIdConstants.TRACE_ID_MDC_KEY);
        return traceId == null || traceId.isBlank() ? NO_REQUEST_ID : traceId;
    }
}
