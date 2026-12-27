import { createFileRoute } from '@tanstack/react-router'
import { useState, type FormEvent } from 'react'
import { postCredentials } from '#/lib/account'
import { useCurrentAccount } from '#/hooks/useCurrentAccount'

export const Route = createFileRoute('/account/change-password')({ component: ChangePassword })

function ChangePassword() {
  const { account } = useCurrentAccount()
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setSaving(true)
    try {
      await postCredentials('password/change', {
        currentPassword: String(form.get('current')),
        password: String(form.get('next')),
      })
      location.assign('/login')
    } catch (error) {
      setError((error as Error).message)
    } finally {
      setSaving(false)
    }
  }

  if (!account) return null
  return <form className="space-y-4" onSubmit={submit}>
    <h1>Change password</h1>
    <label className="block">Current password <input type="password" name="current" required /></label>
    <label className="block">New password <input type="password" name="next" minLength={8} required /></label>
    <button className="underline" disabled={saving}>Save password</button>
    {error && <p role="alert">{error}</p>}
  </form>
}
