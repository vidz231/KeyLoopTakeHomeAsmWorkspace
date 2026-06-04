import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { AuthScreen } from './AuthScreen'

describe('AuthScreen', () => {
  it('shouldCallLoginWhenCredentialsAreSubmitted', async () => {
    const onLogin = vi.fn().mockResolvedValue(undefined)

    render(<AuthScreen onLogin={onLogin} />)

    await userEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(onLogin).toHaveBeenCalledWith({
      email: 'mia.manager@example.com',
      password: 'KeyloopDemo!2026',
    })
  })

  it('shouldShowLoginErrorWhenLoginFails', async () => {
    const onLogin = vi.fn().mockRejectedValue(new Error('Invalid email or password'))

    render(<AuthScreen onLogin={onLogin} />)

    await userEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid email or password')
  })
})
