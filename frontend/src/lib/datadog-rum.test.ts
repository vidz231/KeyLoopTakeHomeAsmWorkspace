import { describe, expect, it, vi } from 'vitest'
import { datadogRumConfig, initializeDatadogRum } from './datadog-rum'

describe('Datadog RUM initialization', () => {
  it('shouldInitializeRumWhenDatadogConfigExists', () => {
    const rumClient = rumClientMock()

    const initialized = initializeDatadogRum(datadogEnv(), rumClient, 'http://localhost:5173')

    expect(initialized).toBe(true)
    expect(rumClient.init).toHaveBeenCalledWith(expect.objectContaining({
      applicationId: 'rum-app-id',
      clientToken: 'rum-client-token',
      site: 'datadoghq.com',
      service: 'keyloop-leads-frontend',
      env: 'local',
      version: '0.0.1-snapshot',
      sessionReplaySampleRate: 0,
      defaultPrivacyLevel: 'mask-user-input',
    }))
    const config = rumClient.init.mock.calls[0]?.[0]
    const tracingRule = config?.allowedTracingUrls?.[0]
    expect(typeof tracingRule).toBe('object')
    expect(typeof tracingRule === 'object' && tracingRule?.match('http://localhost:5173/api/v1/leads')).toBe(true)
    expect(typeof tracingRule === 'object' && tracingRule?.match('http://localhost:8080/api/v1/leads')).toBe(false)
    expect(rumClient.startSessionReplayRecording).not.toHaveBeenCalled()
  })

  it('shouldSkipRumWhenDatadogConfigMissing', () => {
    const rumClient = rumClientMock()

    const initialized = initializeDatadogRum({}, rumClient, 'http://localhost:5173')

    expect(initialized).toBe(false)
    expect(rumClient.init).not.toHaveBeenCalled()
  })

  it('shouldUseSafeSamplingDefaultsWhenDatadogSamplingEnvIsMissing', () => {
    const config = datadogRumConfig({
      VITE_DATADOG_APPLICATION_ID: 'rum-app-id',
      VITE_DATADOG_CLIENT_TOKEN: 'rum-client-token',
    }, 'http://localhost:5173')

    expect(config).toEqual(expect.objectContaining({
      sessionSampleRate: 100,
      sessionReplaySampleRate: 0,
      traceSampleRate: 20,
    }))
  })
})

function datadogEnv(): Partial<ImportMetaEnv> {
  return {
    VITE_DATADOG_APPLICATION_ID: 'rum-app-id',
    VITE_DATADOG_CLIENT_TOKEN: 'rum-client-token',
    VITE_DATADOG_SITE: 'datadoghq.com',
    VITE_DATADOG_ENV: 'local',
    VITE_DATADOG_SERVICE: 'keyloop-leads-frontend',
    VITE_DATADOG_VERSION: '0.0.1-snapshot',
    VITE_DATADOG_SESSION_SAMPLE_RATE: '100',
    VITE_DATADOG_SESSION_REPLAY_SAMPLE_RATE: '0',
    VITE_DATADOG_TRACE_SAMPLE_RATE: '20',
  }
}

function rumClientMock() {
  return {
    init: vi.fn(),
    startSessionReplayRecording: vi.fn(),
  }
}
