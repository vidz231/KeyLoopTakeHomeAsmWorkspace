import { StrictMode } from 'react'
import type { ErrorInfo } from 'react-dom/client'
import { createRoot } from 'react-dom/client'
import { addReactError } from '@datadog/browser-rum-react'
import './index.css'
import App from './App.tsx'
import { initializeDatadogRum } from '@/lib/datadog-rum'

initializeDatadogRum()

createRoot(document.getElementById('root')!, {
  onCaughtError: reportReactError,
  onUncaughtError: reportReactError,
  onRecoverableError: reportReactError,
}).render(
  <StrictMode>
    <App />
  </StrictMode>,
)

function reportReactError(error: unknown, errorInfo: ErrorInfo) {
  addReactError(asError(error), errorInfo)
}

function asError(error: unknown) {
  return error instanceof Error ? error : new Error(String(error))
}
