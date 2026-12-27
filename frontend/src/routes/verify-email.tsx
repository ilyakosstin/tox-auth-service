import { createFileRoute, Link } from '@tanstack/react-router'
import { useEffect, useState, type FormEvent } from 'react'
import { AuthWindow } from '#/components/AuthWindow'
import { linkToken, postCredentials } from '#/lib/account'

export const Route = createFileRoute('/verify-email')({ component: VerifyEmail })

function VerifyEmail() {
  const [token, setToken] = useState(() => new URLSearchParams(location.hash.slice(1)).get('token'))
  const [notice, setNotice] = useState('')
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    const readToken = () => setToken(new URLSearchParams(location.hash.slice(1)).get('token'))
    window.addEventListener('hashchange', readToken)
    return () => window.removeEventListener('hashchange', readToken)
  }, [])

  async function confirm() {
    if (!token) return
    linkToken()
    setSaving(true)
    try {
      await postCredentials('email/confirm', { token })
      setToken(null)
      setNotice('Email confirmed.')
    } catch (error) {
      setNotice((error as Error).message)
    } finally {
      setSaving(false)
    }
  }

  async function resend(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const email = String(new FormData(event.currentTarget).get('email'))
    setSaving(true)
    try {
      await postCredentials('email/confirm/request', { email })
      setNotice('If the account awaits verification, a link will be sent.')
    } catch (error) {
      setNotice((error as Error).message)
    } finally {
      setSaving(false)
    }
  }

  return <AuthWindow>
    {token && <button className="underline" disabled={saving} onClick={confirm}>Confirm email</button>}
    {!token && <form onSubmit={resend} className="space-y-2">
      <label>Email <input name="email" type="email" required /></label>
      <button className="underline" disabled={saving}>Resend verification link</button>
    </form>}
    <p role="status">{notice || (!token ? 'Open the confirmation link from your email.' : '')}</p>
    <Link to="/login" search={{ error: undefined }}>Back to login</Link>
  </AuthWindow>
}
