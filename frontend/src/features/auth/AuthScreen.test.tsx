import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { AuthScreen } from './AuthScreen'

describe('AuthScreen', () => {
  it('shouldNotRenderRegisterSectionWhenLoginPageIsRendered', () => {
    const onLogin = vi.fn().mockResolvedValue(undefined)

    render(<AuthScreen onLogin={onLogin} />)

    expect(screen.getByRole('heading', { name: 'Sign in' })).toBeInTheDocument()
    expect(screen.queryByRole('heading', { name: 'Create account' })).not.toBeInTheDocument()
    expect(screen.queryByText('Admins add Sales and Manager accounts after sign in.')).not.toBeInTheDocument()
    expect(screen.queryByText('Created by admin')).not.toBeInTheDocument()
    expect(screen.queryByText('staff@dealership.com')).not.toBeInTheDocument()
    expect(screen.queryByText('Sales or Manager')).not.toBeInTheDocument()
    expect(screen.queryByText('Website integration users remain API-only and cannot sign in here.')).not.toBeInTheDocument()
  })

  it('shouldNotRenderSidebarWhenLoginPageIsRendered', () => {
    const onLogin = vi.fn().mockResolvedValue(undefined)

    const { container } = render(<AuthScreen onLogin={onLogin} />)

    expect(container.querySelector('main > aside')).not.toBeInTheDocument()
    expect(screen.getByText('Keyloop')).toBeInTheDocument()
  })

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
