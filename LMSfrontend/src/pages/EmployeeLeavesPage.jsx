import { useCallback, useEffect, useState } from 'react'
import { lmsApi } from '../api/lmsApi'
import StatusBadge from '../components/StatusBadge'
import { formatDate } from '../utils/format'

const EMPTY_FORM = {
  leaveTypeId: '',
  startDate: '',
  endDate: '',
  reason: '',
}

export default function EmployeeLeavesPage({ employee, notify }) {
  const [year, setYear] = useState(String(new Date().getFullYear()))
  const [balances, setBalances] = useState([])
  const [leaves, setLeaves] = useState([])
  const [leaveTypes, setLeaveTypes] = useState([])
  const [loading, setLoading] = useState(true)

  const [editingId, setEditingId] = useState(null)
  const [applyForm, setApplyForm] = useState(EMPTY_FORM)
  const [applyError, setApplyError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const refreshLeaves = useCallback(async (empId, selectedYear) => {
    const [bal, hist, types] = await Promise.all([
      lmsApi.getEmployeeBalances(empId, selectedYear || undefined),
      lmsApi.getEmployeeLeaves(empId),
      lmsApi.getLeaveTypes(),
    ])
    setBalances(bal || [])
    setLeaves(hist || [])
    setLeaveTypes(types || [])
  }, [])

  useEffect(() => {
    if (!employee?.id) return
    let active = true
    Promise.all([
      lmsApi.getEmployeeBalances(employee.id, year || undefined),
      lmsApi.getEmployeeLeaves(employee.id),
      lmsApi.getLeaveTypes(),
    ])
      .then(([bal, hist, types]) => {
        if (!active) return
        setBalances(bal || [])
        setLeaves(hist || [])
        setLeaveTypes(types || [])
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
  }, [employee?.id, year, notify])

  if (!employee) {
    return (
      <div className="card">
        <div className="empty-state">No employee selected.</div>
      </div>
    )
  }

  const handleSubmitLeave = async (e) => {
    e.preventDefault()
    setSubmitting(true)
    setApplyError('')
    try {
      const payload = {
        employeeId: employee.id,
        leaveTypeId: Number(applyForm.leaveTypeId),
        startDate: applyForm.startDate,
        endDate: applyForm.endDate,
        reason: applyForm.reason.trim() || null,
      }
      if (editingId) {
        await lmsApi.updateLeave(editingId, payload)
        notify('Leave request updated')
      } else {
        await lmsApi.applyLeave(payload)
        notify('Leave request submitted for Super Admin approval')
      }
      setEditingId(null)
      setApplyForm(EMPTY_FORM)
      await refreshLeaves(employee.id, year)
    } catch (err) {
      setApplyError(err.message)
    } finally {
      setSubmitting(false)
    }
  }

  const startEdit = (req) => {
    setEditingId(req.id)
    setApplyError('')
    setApplyForm({
      leaveTypeId: String(req.leaveTypeId),
      startDate: req.startDate || '',
      endDate: req.endDate || '',
      reason: req.reason || '',
    })
  }

  const cancelEdit = () => {
    setEditingId(null)
    setApplyError('')
    setApplyForm(EMPTY_FORM)
  }

  const handleDeleteLeave = async (req) => {
    if (!window.confirm('Cancel and delete this pending leave request?')) return
    try {
      await lmsApi.deleteLeave(req.id)
      notify('Leave request cancelled')
      if (editingId === req.id) cancelEdit()
      await refreshLeaves(employee.id, year)
    } catch (err) {
      notify(err.message, 'error')
    }
  }

  return (
    <>
      <div className="card">
        <div className="card-header">
          <h2 className="card-title">
            {editingId ? 'Edit Pending Leave Request' : 'Add Leave Request'}
          </h2>
          {editingId && (
            <button type="button" className="btn btn-secondary btn-sm" onClick={cancelEdit}>
              Cancel Edit
            </button>
          )}
        </div>
        <div className="card-body">
          <form className="form-grid" onSubmit={handleSubmitLeave}>
            {applyError && <div className="alert alert-error form-field full">{applyError}</div>}
            <div className="form-field">
              <label className="form-label">Leave Type *</label>
              <select
                className="select"
                required
                value={applyForm.leaveTypeId}
                onChange={(e) => setApplyForm({ ...applyForm, leaveTypeId: e.target.value })}
              >
                <option value="">Select leave type</option>
                {leaveTypes.map((lt) => (
                  <option key={lt.id} value={lt.id}>
                    {lt.name} ({lt.isPaid ? 'Paid' : 'Unpaid'})
                  </option>
                ))}
              </select>
            </div>
            <div className="form-field">
              <label className="form-label">Reason</label>
              <input
                className="input"
                maxLength={255}
                placeholder="Short reason (optional)"
                value={applyForm.reason}
                onChange={(e) => setApplyForm({ ...applyForm, reason: e.target.value })}
              />
            </div>
            <div className="form-field">
              <label className="form-label">Start Date *</label>
              <input
                type="date"
                className="input"
                required
                value={applyForm.startDate}
                onChange={(e) => setApplyForm({ ...applyForm, startDate: e.target.value })}
              />
            </div>
            <div className="form-field">
              <label className="form-label">End Date *</label>
              <input
                type="date"
                className="input"
                required
                value={applyForm.endDate}
                onChange={(e) => setApplyForm({ ...applyForm, endDate: e.target.value })}
              />
            </div>
            <div className="form-field full" style={{ alignItems: 'flex-end' }}>
              <button type="submit" className="btn btn-primary" disabled={submitting}>
                {submitting
                  ? 'Saving…'
                  : editingId
                    ? 'Update Leave Request'
                    : 'Add Leave Request'}
              </button>
            </div>
          </form>
        </div>
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">My Leave Balances</h2>
          <input
            type="number"
            className="input"
            style={{ width: 100 }}
            min="2000"
            max="2100"
            value={year}
            onChange={(e) => setYear(e.target.value)}
            aria-label="Balance year"
          />
        </div>
        {loading ? (
          <div className="empty-state">Loading balances…</div>
        ) : balances.length === 0 ? (
          <div className="empty-state">No leave balances found for {year}.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Leave Type</th>
                  <th>Allocated</th>
                  <th>Used</th>
                  <th>Remaining</th>
                </tr>
              </thead>
              <tbody>
                {balances.map((b) => (
                  <tr key={b.id}>
                    <td>
                      <strong>{b.leaveTypeName}</strong>
                    </td>
                    <td>{b.totalDays}</td>
                    <td>{b.usedDays}</td>
                    <td>
                      <strong>{b.balanceDays}</strong>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">My Leave Requests ({leaves.length})</h2>
        </div>
        {loading ? (
          <div className="empty-state">Loading leave history…</div>
        ) : leaves.length === 0 ? (
          <div className="empty-state">No leave requests submitted yet.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Leave Type</th>
                  <th>Dates</th>
                  <th>Days</th>
                  <th>Reason</th>
                  <th>Status</th>
                  <th className="text-right">Actions</th>
                </tr>
              </thead>
              <tbody>
                {leaves.map((req) => (
                  <tr key={req.id}>
                    <td>
                      <div>
                        <strong>{req.leaveTypeName}</strong>
                      </div>
                      <StatusBadge
                        status={req.isPaid ? 'PAID' : 'UNPAID'}
                        label={req.isPaid ? 'Paid' : 'Unpaid'}
                      />
                    </td>
                    <td>
                      {formatDate(req.startDate)} – {formatDate(req.endDate)}
                    </td>
                    <td>{req.totalDays}</td>
                    <td style={{ maxWidth: 280 }}>
                      <div>{req.reason || '—'}</div>
                      {req.rejectionReason && (
                        <div className="text-muted" style={{ color: 'var(--danger)' }}>
                          Rejected: {req.rejectionReason}
                        </div>
                      )}
                    </td>
                    <td>
                      <StatusBadge status={req.status} />
                    </td>
                    <td className="text-right">
                      {req.status === 'PENDING' ? (
                        <div className="toolbar-group" style={{ justifyContent: 'flex-end' }}>
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            onClick={() => startEdit(req)}
                          >
                            Edit
                          </button>
                          <button
                            type="button"
                            className="btn btn-danger btn-sm"
                            onClick={() => handleDeleteLeave(req)}
                          >
                            Cancel
                          </button>
                        </div>
                      ) : (
                        <span className="text-muted">—</span>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </>
  )
}
