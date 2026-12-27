import { createFileRoute, Link } from '@tanstack/react-router'
import { useState } from 'react'
import type { FormEvent } from 'react'

import { AuthButton } from '#/components/AuthButton.tsx'
import { AuthInput } from '#/components/AuthInput.tsx'
import { AuthWindow } from '#/components/AuthWindow.tsx'
import { useCsrfToken } from '#/hooks/useCsrfToken.ts'

export const Route = createFileRoute('/register')({ component: Register })

function Register() {
  const { token: csrfToken, parameterName: csrfParameterName } = useCsrfToken()

  const [notice, setNotice] = useState('')

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    const formData = new FormData(event.currentTarget)
    const username = String(formData.get('username') ?? '')
    const password = String(formData.get('password') ?? '')
    if (password !== formData.get("repeatPassword")) {
      setNotice("Passwords do not match.")
      return
    }
    const email = String(formData.get('email') ?? '')
    const profileName = String(formData.get('profileName') ?? '')
    const headers = {
      'Content-Type': 'application/json',
      'X-XSRF-TOKEN': csrfToken,
    }

    const body: Record<string, string | null> = {
      username,
      password,
      email: email === '' ? null : email,
      profileName: profileName === '' ? null : profileName,
    }

    const response = await fetch('/api/register', {
      method: 'POST',
      credentials: 'include',
      headers: headers,
      body: JSON.stringify(body),
      redirect: 'error',
    })

    if (response.status === 200) {
      ;(event.target as HTMLFormElement).submit()
    } else if (response.status === 202) {
      setNotice('Check your email to activate your Tox account.')
    } else {
      setNotice('Could not create account. Check the fields and try again.')
    }
  }

  return (
    <AuthWindow>
      <form
        className="space-y-4"
        onSubmit={handleSubmit}
        method="post"
        action="/spring/login"
      >
        <AuthInput name="username" placeholder="Username" />
        <AuthInput name="email" placeholder="Email (optional)" />
        <AuthInput name="profileName" placeholder="Profile name (optional)" />
        <AuthInput name="password" type="password" placeholder="Password" />
        <AuthInput
          name="repeatPassword"
          type="password"
          placeholder="Repeat password"
        />
        <AuthButton type="submit" disabled={!csrfToken}>Register</AuthButton>
        {notice && <p role="status">{notice}</p>}
        <input type="hidden" name={csrfParameterName} value={csrfToken} />
      </form>
      <div className="pt-2 text-center">
        <Link
          to="/login"
          search={{ error: undefined }}
          className="text-sm font-medium text-coffee-light hover:underline"
        >
          I already have an account
        </Link>
      </div>
    </AuthWindow>
  )
}
