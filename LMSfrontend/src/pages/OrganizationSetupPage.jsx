import { useState } from 'react'
import { lmsApi } from '../api/lmsApi'

export default function OrganizationSetupPage({ user, onCreated, onLogout, notify }) {
  const [name, setName] = useState('')
  const [code, setCode] = useState('')
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)

  const handleSubmit = async (e) => {
    e.preventDefault()
    setSaving(true)
    setError('')
    try {
      await lmsApi.createOrganization({
        name: name.trim(),
        code: code.trim().toUpperCase(),
      })
      notify('Organization created! Entering Super Admin workspace.')
      await onCreated()
    } catch (err) {
      setError(err.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="login-page">
      <div className="login-card">
        <div className="login-brand">
          <div className="brand-mark">WP</div>
          <div>
            <h1 className="login-title">Create Your Organization</h1>
            <p className="login-subtitle">Signed in as {user.email}</p>
          </div>
        </div>

        <p style={{ margin: 0, color: 'var(--text-secondary)', fontSize: 13 }}>
          Set up your organization first. You will become the <strong>Super Admin</strong> and can
          then add employees with their roles.
        </p>

        <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {error && <div className="alert alert-error">{error}</div>}
          <div className="form-field">
            <label className="form-label">Organization Name *</label>
            <input
              className="input"
              required
              maxLength={150}
              placeholder="Acme Technologies"
              value={name}
              onChange={(e) => setName(e.target.value)}
            />
          </div>
          <div className="form-field">
            <label className="form-label">Organization Code *</label>
            <input
              className="input"
              required
              maxLength={30}
              placeholder="ACME"
              value={code}
              onChange={(e) => setCode(e.target.value)}
            />
          </div>
          <button type="submit" className="btn btn-primary" disabled={saving}>
            {saving ? 'Creating…' : 'Create Organization & Continue'}
          </button>
          <button type="button" className="btn btn-secondary" onClick={onLogout}>
            Sign Out
          </button>
        </form>
      </div>
    </div>
  )
}
