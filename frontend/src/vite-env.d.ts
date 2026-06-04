/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_DATADOG_APPLICATION_ID?: string
  readonly VITE_DATADOG_CLIENT_TOKEN?: string
  readonly VITE_DATADOG_SITE?: string
  readonly VITE_DATADOG_ENV?: string
  readonly VITE_DATADOG_SERVICE?: string
  readonly VITE_DATADOG_VERSION?: string
  readonly VITE_DATADOG_SESSION_SAMPLE_RATE?: string
  readonly VITE_DATADOG_SESSION_REPLAY_SAMPLE_RATE?: string
  readonly VITE_DATADOG_TRACE_SAMPLE_RATE?: string
  readonly VITE_DATADOG_ALLOWED_TRACING_ORIGIN?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
