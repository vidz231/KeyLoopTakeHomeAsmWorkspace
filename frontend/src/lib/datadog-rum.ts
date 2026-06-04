import { datadogRum } from '@datadog/browser-rum'

type RumClient = Pick<typeof datadogRum, 'init' | 'startSessionReplayRecording'>
type DatadogRumEnv = Partial<ImportMetaEnv>

type DatadogRumConfig = {
  applicationId: string
  clientToken: string
  site: string
  service: string
  env: string
  version: string
  sessionSampleRate: number
  sessionReplaySampleRate: number
  traceSampleRate: number
  allowedTracingOrigin: string
}

const DEFAULT_SITE = 'datadoghq.com'
const DEFAULT_ENV = 'local'
const DEFAULT_SERVICE = 'keyloop-leads-frontend'
const DEFAULT_VERSION = '0.0.1-snapshot'
const DEFAULT_SESSION_SAMPLE_RATE = 100
const DEFAULT_SESSION_REPLAY_SAMPLE_RATE = 0
const DEFAULT_TRACE_SAMPLE_RATE = 20

export function initializeDatadogRum(
  env: DatadogRumEnv = import.meta.env,
  rumClient: RumClient = datadogRum,
  locationOrigin = window.location.origin,
) {
  const config = datadogRumConfig(env, locationOrigin)
  if (!config) {
    return false
  }

  rumClient.init({
    applicationId: config.applicationId,
    clientToken: config.clientToken,
    site: config.site,
    service: config.service,
    env: config.env,
    version: config.version,
    sessionSampleRate: config.sessionSampleRate,
    sessionReplaySampleRate: config.sessionReplaySampleRate,
    trackUserInteractions: true,
    trackResources: true,
    trackLongTasks: true,
    defaultPrivacyLevel: 'mask-user-input',
    allowedTracingUrls: [
      {
        match: firstPartyApiUrl(config.allowedTracingOrigin),
        propagatorTypes: ['datadog', 'tracecontext'],
      },
    ],
    traceSampleRate: config.traceSampleRate,
    traceContextInjection: 'sampled',
  })

  if (config.sessionReplaySampleRate > 0) {
    rumClient.startSessionReplayRecording()
  }

  return true
}

export function datadogRumConfig(env: DatadogRumEnv, locationOrigin: string): DatadogRumConfig | undefined {
  const applicationId = normalize(env.VITE_DATADOG_APPLICATION_ID)
  const clientToken = normalize(env.VITE_DATADOG_CLIENT_TOKEN)
  if (!applicationId || !clientToken) {
    return undefined
  }

  return {
    applicationId,
    clientToken,
    site: normalize(env.VITE_DATADOG_SITE) ?? DEFAULT_SITE,
    service: normalize(env.VITE_DATADOG_SERVICE) ?? DEFAULT_SERVICE,
    env: normalize(env.VITE_DATADOG_ENV) ?? DEFAULT_ENV,
    version: normalize(env.VITE_DATADOG_VERSION) ?? DEFAULT_VERSION,
    sessionSampleRate: percentage(env.VITE_DATADOG_SESSION_SAMPLE_RATE, DEFAULT_SESSION_SAMPLE_RATE),
    sessionReplaySampleRate: percentage(
      env.VITE_DATADOG_SESSION_REPLAY_SAMPLE_RATE,
      DEFAULT_SESSION_REPLAY_SAMPLE_RATE,
    ),
    traceSampleRate: percentage(env.VITE_DATADOG_TRACE_SAMPLE_RATE, DEFAULT_TRACE_SAMPLE_RATE),
    allowedTracingOrigin: normalize(env.VITE_DATADOG_ALLOWED_TRACING_ORIGIN) ?? locationOrigin,
  }
}

function firstPartyApiUrl(origin: string) {
  return (url: string) => url.startsWith(`${origin}/api/`)
}

function percentage(value: string | undefined, defaultValue: number) {
  if (value === undefined || value.trim() === '') {
    return defaultValue
  }
  const parsed = Number(value)
  if (!Number.isFinite(parsed) || parsed < 0 || parsed > 100) {
    return defaultValue
  }
  return parsed
}

function normalize(value: string | undefined) {
  if (value === undefined) {
    return undefined
  }
  const trimmed = value.trim()
  return trimmed === '' ? undefined : trimmed
}
