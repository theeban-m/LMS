import { useCallback, useEffect, useState } from 'react'
import { lmsApi } from '../api/lmsApi'
import { PlusIcon } from '../components/Icons'
import Modal from '../components/Modal'
import StatusBadge from '../components/StatusBadge'
import { formatCurrency, formatDate } from '../utils/format'

const EMPTY_SALARY = {
  basicSalary: '',
  hra: '0',
  allowances: '0',
  deductions: '0',
  effectiveFrom: new Date().toISOString().slice(0, 10),
  effectiveTo: '',
}

export default function SalariesPage({ notify }) {
  const [employees, setEmployees] = useState([])
  const [selectedEmpId, setSelectedEmpId] = useState('')
  const [activeSalary, setActiveSalary] = useState(null)
  const [history, setHistory] = useState([])
  const [loading, setLoading] = useState(false)

  const [modalMode, setModalMode] = useState(null) // 'assign' | 'edit'
  const [form, setForm] = useState(EMPTY_SALARY)
  const [formError, setFormError] = useState('')
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    lmsApi
      .getEmployees()
      .then((list) => {
        setEmployees(list || [])
        if (list?.length) {
          setSelectedEmpId(String(list[0].id))
        }
      })
      .catch((err) => notify(err.message, 'error'))
  }, [notify])

  const loadSalaryData = useCallback(async (empId) => {
    if (!empId) return
    setLoading(true)
    try {
      const [activeRes, historyRes] = await Promise.allSettled([
        lmsApi.getActiveSalary(empId),
        lmsApi.getSalaryHistory(empId),
      ])
      setActiveSalary(activeRes.status === 'fulfilled' ? activeRes.value : null)
      setHistory(historyRes.status === 'fulfilled' ? historyRes.value || [] : [])
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    if (!selectedEmpId) return
    let active = true
    Promise.allSettled([
      lmsApi.getActiveSalary(selectedEmpId),
      lmsApi.getSalaryHistory(selectedEmpId),
    ]).then(([activeRes, historyRes]) => {
      if (!active) return
      setActiveSalary(activeRes.status === 'fulfilled' ? activeRes.value : null)
      setHistory(historyRes.status === 'fulfilled' ? historyRes.value || [] : [])
      setLoading(false)
    })
    return () => {
      active = false
    }
  }, [selectedEmpId])

  const openAssign = () => {
    setModalMode('assign')
    setForm(EMPTY_SALARY)
    setFormError('')
  }

  const openEdit = () => {
    if (!activeSalary) return
    setModalMode('edit')
    setForm({
      basicSalary: String(activeSalary.basicSalary ?? ''),
      hra: String(activeSalary.hra ?? '0'),
      allowances: String(activeSalary.allowances ?? '0'),
      deductions: String(activeSalary.deductions ?? '0'),
      effectiveFrom: activeSalary.effectiveFrom || '',
      effectiveTo: activeSalary.effectiveTo || '',
    })
    setFormError('')
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (!selectedEmpId) return
    setSaving(true)
    setFormError('')
    try {
      const basePayload = {
        basicSalary: Number(form.basicSalary),
        hra: Number(form.hra),
        allowances: Number(form.allowances),
        deductions: Number(form.deductions),
        effectiveFrom: form.effectiveFrom,
      }
      if (modalMode === 'edit' && activeSalary) {
        await lmsApi.updateSalary(activeSalary.id, {
          ...basePayload,
          effectiveTo: form.effectiveTo || null,
        })
        notify('Salary record updated')
      } else {
        await lmsApi.assignSalary({
          employeeId: Number(selectedEmpId),
          ...basePayload,
        })
        notify('Salary assigned successfully')
      }
      setModalMode(null)
      loadSalaryData(selectedEmpId)
    } catch (err) {
      setFormError(err.message)
    } finally {
      setSaving(false)
    }
  }

  const previewGross =
    Number(form.basicSalary || 0) + Number(form.hra || 0) + Number(form.allowances || 0)
  const previewNet = previewGross - Number(form.deductions || 0)

  return (
    <>
      <div className="toolbar">
        <div className="toolbar-group">
          <select
            className="select"
            style={{ width: 280 }}
            value={selectedEmpId}
            onChange={(e) => setSelectedEmpId(e.target.value)}
          >
            <option value="">Select employee</option>
            {employees.map((emp) => (
              <option key={emp.id} value={emp.id}>
                {emp.firstName} {emp.lastName} ({emp.employeeCode})
              </option>
            ))}
          </select>
        </div>
        <button
          type="button"
          className="btn btn-primary"
          disabled={!selectedEmpId}
          onClick={openAssign}
        >
          <PlusIcon size={16} />
          Assign / Revise Salary
        </button>
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Active Salary Structure</h2>
          {activeSalary && (
            <button type="button" className="btn btn-secondary btn-sm" onClick={openEdit}>
              Edit Active Record
            </button>
          )}
        </div>
        {loading ? (
          <div className="empty-state">Loading salary details…</div>
        ) : !activeSalary ? (
          <div className="empty-state">
            No active salary assigned for this employee. Click &ldquo;Assign / Revise Salary&rdquo; to set one.
          </div>
        ) : (
          <div className="card-body">
            <div className="stats-grid">
              <div className="stat-card">
                <span className="stat-label">Basic Salary</span>
                <span className="stat-value">{formatCurrency(activeSalary.basicSalary)}</span>
              </div>
              <div className="stat-card">
                <span className="stat-label">HRA + Allowances</span>
                <span className="stat-value">
                  {formatCurrency(Number(activeSalary.hra) + Number(activeSalary.allowances))}
                </span>
                <span className="stat-hint">
                  HRA {formatCurrency(activeSalary.hra)} · Allow. {formatCurrency(activeSalary.allowances)}
                </span>
              </div>
              <div className="stat-card">
                <span className="stat-label">Gross Salary</span>
                <span className="stat-value">{formatCurrency(activeSalary.grossSalary)}</span>
                <span className="stat-hint">
                  Deductions: {formatCurrency(activeSalary.deductions)}
                </span>
              </div>
              <div className="stat-card">
                <span className="stat-label">Net Salary</span>
                <span className="stat-value" style={{ color: 'var(--success)' }}>
                  {formatCurrency(activeSalary.netSalary)}
                </span>
                <span className="stat-hint">
                  Effective from {formatDate(activeSalary.effectiveFrom)}
                </span>
              </div>
            </div>
          </div>
        )}
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Salary Revision History ({history.length})</h2>
        </div>
        {loading ? (
          <div className="empty-state">Loading history…</div>
        ) : history.length === 0 ? (
          <div className="empty-state">No salary history found.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Effective Period</th>
                  <th>Basic</th>
                  <th>HRA</th>
                  <th>Allowances</th>
                  <th>Gross</th>
                  <th>Deductions</th>
                  <th>Net</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {history.map((item) => (
                  <tr key={item.id}>
                    <td>
                      {formatDate(item.effectiveFrom)}
                      {item.effectiveTo ? ` – ${formatDate(item.effectiveTo)}` : ' – Present'}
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
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {modalMode && (
        <Modal
          title={modalMode === 'edit' ? 'Edit Active Salary' : 'Assign / Revise Salary'}
          onClose={() => setModalMode(null)}
          footer={
            <>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => setModalMode(null)}
              >
                Cancel
              </button>
              <button
                type="submit"
                form="salary-form"
                className="btn btn-primary"
                disabled={saving}
              >
                {saving ? 'Saving…' : modalMode === 'edit' ? 'Update Salary' : 'Assign Salary'}
              </button>
            </>
          }
        >
          <form id="salary-form" className="form-grid" onSubmit={handleSubmit}>
            {formError && <div className="alert alert-error form-field full">{formError}</div>}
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
            <div className="form-field">
              <label className="form-label">Effective From *</label>
              <input
                type="date"
                className="input"
                required
                value={form.effectiveFrom}
                onChange={(e) => setForm({ ...form, effectiveFrom: e.target.value })}
              />
            </div>
            {modalMode === 'edit' && (
              <div className="form-field">
                <label className="form-label">Effective To</label>
                <input
                  type="date"
                  className="input"
                  value={form.effectiveTo}
                  onChange={(e) => setForm({ ...form, effectiveTo: e.target.value })}
                />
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
