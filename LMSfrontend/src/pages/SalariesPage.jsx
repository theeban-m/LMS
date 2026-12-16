import { useCallback, useEffect, useState } from 'react'
import { lmsApi } from '../api/lmsApi'
import { PlusIcon } from '../components/Icons'
import Modal from '../components/Modal'
import StatusBadge from '../components/StatusBadge'
import { formatCurrency } from '../utils/format'

const EMPTY_SALARY = {
  name: '',
  basicSalary: '',
  hra: '0',
  allowances: '0',
  deductions: '0',
  isActive: true,
}

export default function SalariesPage({ notify }) {
  const [salaries, setSalaries] = useState([])
  const [loading, setLoading] = useState(true)

  const [modalOpen, setModalOpen] = useState(false)
  const [editing, setEditing] = useState(null)
  const [form, setForm] = useState(EMPTY_SALARY)
  const [formError, setFormError] = useState('')
  const [saving, setSaving] = useState(false)

  const loadSalaries = useCallback(async () => {
    setLoading(true)
    try {
      const list = await lmsApi.getSalaries()
      setSalaries(list || [])
    } catch (err) {
      notify(err.message, 'error')
    } finally {
      setLoading(false)
    }
  }, [notify])

  useEffect(() => {
    let active = true
    lmsApi
      .getSalaries()
      .then((list) => {
        if (active) setSalaries(list || [])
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

  const openCreate = () => {
    setEditing(null)
    setForm(EMPTY_SALARY)
    setFormError('')
    setModalOpen(true)
  }

  const openEdit = (sal) => {
    setEditing(sal)
    setForm({
      name: sal.name || '',
      basicSalary: String(sal.basicSalary ?? ''),
      hra: String(sal.hra ?? '0'),
      allowances: String(sal.allowances ?? '0'),
      deductions: String(sal.deductions ?? '0'),
      isActive: sal.isActive ?? true,
    })
    setFormError('')
    setModalOpen(true)
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setSaving(true)
    setFormError('')
    try {
      const payload = {
        name: form.name.trim(),
        basicSalary: Number(form.basicSalary),
        hra: Number(form.hra),
        allowances: Number(form.allowances),
        deductions: Number(form.deductions),
        isActive: form.isActive,
      }
      if (editing) {
        await lmsApi.updateSalary(editing.id, payload)
        notify('Salary structure updated successfully')
      } else {
        await lmsApi.createSalary(payload)
        notify('Salary structure created successfully')
      }
      setModalOpen(false)
      loadSalaries()
    } catch (err) {
      setFormError(err.message)
    } finally {
      setSaving(false)
    }
  }

  const handleDelete = async (sal) => {
    try {
      await lmsApi.deleteSalary(sal.id)
      notify(`Deleted "${sal.name}"`)
      loadSalaries()
    } catch (err) {
      notify(err.message, 'error')
    }
  }

  const previewGross =
    Number(form.basicSalary || 0) + Number(form.hra || 0) + Number(form.allowances || 0)
  const previewNet = previewGross - Number(form.deductions || 0)

  return (
    <>
      <div className="toolbar">
        <div className="toolbar-group">
          <span className="text-muted">
            Manage master salary structures and map them to employees.
          </span>
        </div>
        <button type="button" className="btn btn-primary" onClick={openCreate}>
          <PlusIcon size={16} />
          Add Salary Structure
        </button>
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Salary Master ({salaries.length})</h2>
        </div>
        {loading ? (
          <div className="empty-state">Loading salary structures…</div>
        ) : salaries.length === 0 ? (
          <div className="empty-state">
            No salary structures found. Click &ldquo;Add Salary Structure&rdquo; to create one.
          </div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Name</th>
                  <th>Basic</th>
                  <th>HRA</th>
                  <th>Allowances</th>
                  <th>Gross</th>
                  <th>Deductions</th>
                  <th>Net</th>
                  <th>Status</th>
                  <th className="text-right">Actions</th>
                </tr>
              </thead>
              <tbody>
                {salaries.map((item) => (
                  <tr key={item.id}>
                    <td className="mono">#{item.id}</td>
                    <td>
                      <strong>{item.name}</strong>
                    </td>
                    <td>{formatCurrency(item.basicSalary)}</td>
                    <td>{formatCurrency(item.hra)}</td>
                    <td>{formatCurrency(item.allowances)}</td>
                    <td>{formatCurrency(item.grossSalary)}</td>
                    <td>{formatCurrency(item.deductions)}</td>
                    <td>
                      <strong>{formatCurrency(item.netSalary)}</strong>
                    </td>
                    <td>
                      <StatusBadge status={item.isActive ? 'ACTIVE' : 'INACTIVE'} />
                    </td>
                    <td className="text-right">
                      <div className="toolbar-group" style={{ justifyContent: 'flex-end' }}>
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          onClick={() => openEdit(item)}
                        >
                          Edit
                        </button>
                        <button
                          type="button"
                          className="btn btn-danger btn-sm"
                          onClick={() => handleDelete(item)}
                        >
                          Delete
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {modalOpen && (
        <Modal
          title={editing ? `Edit ${editing.name}` : 'Add Salary Structure'}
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
                form="salary-form"
                className="btn btn-primary"
                disabled={saving}
              >
                {saving ? 'Saving…' : editing ? 'Save Changes' : 'Create Salary'}
              </button>
            </>
          }
        >
          <form id="salary-form" className="form-grid" onSubmit={handleSubmit}>
            {formError && <div className="alert alert-error form-field full">{formError}</div>}
            <div className="form-field full">
              <label className="form-label">Structure Name *</label>
              <input
                className="input"
                required
                maxLength={100}
                placeholder="e.g. Junior Engineer, Senior Developer"
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
              />
            </div>
            <div className="form-field">
              <label className="form-label">Basic Salary *</label>
              <input
                type="number"
                step="0.01"
                min="0"
                className="input"
                required
                value={form.basicSalary}
                onChange={(e) => setForm({ ...form, basicSalary: e.target.value })}
              />
            </div>
            <div className="form-field">
              <label className="form-label">HRA *</label>
              <input
                type="number"
                step="0.01"
                min="0"
                className="input"
                required
                value={form.hra}
                onChange={(e) => setForm({ ...form, hra: e.target.value })}
              />
            </div>
            <div className="form-field">
              <label className="form-label">Allowances *</label>
              <input
                type="number"
                step="0.01"
                min="0"
                className="input"
                required
                value={form.allowances}
                onChange={(e) => setForm({ ...form, allowances: e.target.value })}
              />
            </div>
            <div className="form-field">
              <label className="form-label">Deductions *</label>
              <input
                type="number"
                step="0.01"
                min="0"
                className="input"
                required
                value={form.deductions}
                onChange={(e) => setForm({ ...form, deductions: e.target.value })}
              />
            </div>
            {editing && (
              <div className="form-field full">
                <label style={{ display: 'flex', alignItems: 'center', gap: 8, cursor: 'pointer' }}>
                  <input
                    type="checkbox"
                    checked={form.isActive}
                    onChange={(e) => setForm({ ...form, isActive: e.target.checked })}
                  />
                  <span>Active (available for employee assignment &amp; payroll)</span>
                </label>
              </div>
            )}
            <div className="alert alert-info form-field full">
              Preview — Gross: <strong>{formatCurrency(previewGross)}</strong> · Net:{' '}
              <strong>{formatCurrency(previewNet)}</strong>
            </div>
          </form>
        </Modal>
      )}
    </>
  )
}
