import { createFileRoute, Link } from '@tanstack/react-router'
import { useEffect, useState, type FormEvent } from 'react'
import { AuthWindow } from '#/components/AuthWindow'
import { linkToken, postCredentials } from '#/lib/account'

export const Route = createFileRoute('/reset-password')({ component: ResetPassword })

function ResetPassword() {
  const [token, setToken] = useState(() => new URLSearchParams(location.hash.slice(1)).get('token'))
  const [notice, setNotice] = useState('')
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    const readToken = () => setToken(new URLSearchParams(location.hash.slice(1)).get('token'))
    window.addEventListener('hashchange', readToken)
    return () => window.removeEventListener('hashchange', readToken)
  }, [])

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setSaving(true)
    try {
      if (token) {
        linkToken()
        await postCredentials('password/reset', { token, password: String(form.get('password')) })
        setToken(null)
        setNotice('Password reset. You can now sign in.')
      } else {
        await postCredentials('password/reset/request', { email: String(form.get('email')) })
        setNotice('If this email belongs to a verified Tox account, a link will be sent.')
      }
    } catch (error) {
      setNotice((error as Error).message)
    } finally {
      setSaving(false)
    }
  }

  return <AuthWindow>
    <form className="space-y-4" onSubmit={submit}>
      {token
        ? <label>New password <input name="password" type="password" minLength={8} required /></label>
        : <label>Email <input name="email" type="email" required /></label>}
      <button className="underline" disabled={saving}>{token ? 'Reset password' : 'Send reset link'}</button>
    </form>
    <p role="status">{notice}</p>
    <Link to="/login" search={{ error: undefined }}>Back to login</Link>
  </AuthWindow>
}
