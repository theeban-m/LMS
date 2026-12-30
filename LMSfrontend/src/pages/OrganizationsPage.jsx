import { useCallback, useEffect, useState } from 'react'
import { lmsApi } from '../api/lmsApi'
import { PlusIcon } from '../components/Icons'
import Modal from '../components/Modal'
import StatusBadge from '../components/StatusBadge'
import { formatDateTime } from '../utils/format'

export default function OrganizationsPage({ notify }) {
  const [organizations, setOrganizations] = useState([])
  const [loading, setLoading] = useState(true)
  const [modalOpen, setModalOpen] = useState(false)
  const [form, setForm] = useState({ name: '', code: '' })
  const [formError, setFormError] = useState('')
  const [saving, setSaving] = useState(false)

  const refreshOrganizations = useCallback(async () => {
    const list = await lmsApi.getOrganizations()
    setOrganizations(list || [])
  }, [])

  useEffect(() => {
    let active = true
    lmsApi
      .getOrganizations()
      .then((list) => {
        if (active) setOrganizations(list || [])
      })
      .catch((err) => {
        if (active) notify(err.message, 'error')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [notify])

  const handleCreate = async (e) => {
    e.preventDefault()
    setSaving(true)
    setFormError('')
    try {
      await lmsApi.createOrganization({
        name: form.name.trim(),
        code: form.code.trim().toUpperCase(),
      })
      notify('Organization created successfully')
      setModalOpen(false)
      setForm({ name: '', code: '' })
      await refreshOrganizations()
    } catch (err) {
      setFormError(err.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <>
      <div className="toolbar">
        <div />
        <button
          type="button"
          className="btn btn-primary"
          onClick={() => {
            setFormError('')
            setModalOpen(true)
          }}
        >
          <PlusIcon size={16} />
          New Organization
        </button>
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Organizations ({organizations.length})</h2>
        </div>
        {loading ? (
          <div className="empty-state">Loading organizations…</div>
        ) : organizations.length === 0 ? (
          <div className="empty-state">No organizations created yet.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Code</th>
                  <th>Organization Name</th>
                  <th>Owner Email</th>
                  <th>Status</th>
                  <th>Created</th>
                </tr>
              </thead>
              <tbody>
                {organizations.map((org) => (
                  <tr key={org.id}>
                    <td className="mono">{org.code}</td>
                    <td>
                      <strong>{org.name}</strong>
                    </td>
                    <td>{org.ownerEmail}</td>
                    <td>
                      <StatusBadge status={org.isActive !== false ? 'ACTIVE' : 'INACTIVE'} />
                    </td>
                    <td>{formatDateTime(org.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {modalOpen && (
        <Modal
          title="Create Organization"
          onClose={() => setModalOpen(false)}
          footer={
            <>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => setModalOpen(false)}
              >
                Cancel
              </button>
              <button
                type="submit"
                form="org-create-form"
                className="btn btn-primary"
                disabled={saving}
              >
                {saving ? 'Creating…' : 'Create Organization'}
              </button>
            </>
          }
        >
          <form id="org-create-form" className="form-grid" onSubmit={handleCreate}>
            {formError && <div className="alert alert-error form-field full">{formError}</div>}
            <div className="form-field">
              <label className="form-label">Organization Name *</label>
              <input
                className="input"
                required
                maxLength={150}
                placeholder="Acme Technologies"
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
              />
            </div>
            <div className="form-field">
              <label className="form-label">Code *</label>
              <input
                className="input"
                required
                maxLength={30}
                placeholder="ACME"
                value={form.code}
                onChange={(e) => setForm({ ...form, code: e.target.value })}
              />
            </div>
          </form>
        </Modal>
      )}
    </>
  )
}
