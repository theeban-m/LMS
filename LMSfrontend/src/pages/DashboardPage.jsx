import { useEffect, useState } from 'react'
import { lmsApi } from '../api/lmsApi'
import Modal from '../components/Modal'
import StatusBadge from '../components/StatusBadge'
import { formatCurrency, formatDate, formatMonthYear } from '../utils/format'

export default function DashboardPage({ onNavigate, notify }) {
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [data, setData] = useState({
    employees: [],
    departments: [],
    pendingLeaves: [],
    payrollRuns: [],
  })

  const [rejectTarget, setRejectTarget] = useState(null)
  const [rejectReason, setRejectReason] = useState('')
  const [submittingReject, setSubmittingReject] = useState(false)

  useEffect(() => {
    let active = true
    async function load() {
      setLoading(true)
      setError('')
      try {
        const [employees, departments, pendingLeaves, payrollRuns] = await Promise.all([
          lmsApi.getEmployees(),
          lmsApi.getDepartments(),
          lmsApi.getLeaves('PENDING'),
          lmsApi.getPayrollRuns(),
        ])
        if (active) {
          setData({
            employees: employees || [],
            departments: departments || [],
            pendingLeaves: pendingLeaves || [],
            payrollRuns: payrollRuns || [],
          })
        }
      } catch (err) {
        if (active) setError(err.message)
      } finally {
        if (active) setLoading(false)
      }
    }
    load()
    return () => {
      active = false
    }
  }, [])

  const activeEmployees = data.employees.filter((e) => e.status === 'ACTIVE').length
  const latestPayroll = data.payrollRuns[0] || null

  const handleQuickApprove = async (id) => {
    try {
      await lmsApi.approveLeave(id)
      notify('Leave request approved')
      setData((prev) => ({
        ...prev,
        pendingLeaves: prev.pendingLeaves.filter((l) => l.id !== id),
      }))
    } catch (err) {
      notify(err.message, 'error')
    }
  }

  const handleQuickReject = async (e) => {
    e.preventDefault()
    if (!rejectTarget) return
    setSubmittingReject(true)
    try {
      await lmsApi.rejectLeave(rejectTarget.id, rejectReason.trim())
      notify('Leave request rejected')
      setData((prev) => ({
        ...prev,
        pendingLeaves: prev.pendingLeaves.filter((l) => l.id !== rejectTarget.id),
      }))
      setRejectTarget(null)
      setRejectReason('')
    } catch (err) {
      notify(err.message, 'error')
    } finally {
      setSubmittingReject(false)
    }
  }

  return (
    <>
      {error && <div className="alert alert-error">{error}</div>}

      <div className="stats-grid">
        <div className="stat-card">
          <span className="stat-label">Active Employees</span>
          <span className="stat-value">{loading ? '—' : activeEmployees}</span>
          <span className="stat-hint">{data.employees.length} total registered</span>
        </div>
        <div className="stat-card">
          <span className="stat-label">Departments</span>
          <span className="stat-value">{loading ? '—' : data.departments.length}</span>
          <span className="stat-hint">Active organization units</span>
        </div>
        <div className="stat-card">
          <span className="stat-label">Pending Leaves</span>
          <span className="stat-value">{loading ? '—' : data.pendingLeaves.length}</span>
          <span className="stat-hint">Awaiting Super Admin approval</span>
        </div>
        <div className="stat-card">
          <span className="stat-label">Latest Payroll</span>
          <span className="stat-value">
            {loading ? '—' : latestPayroll ? formatCurrency(latestPayroll.totalNet) : 'None'}
          </span>
          <span className="stat-hint">
            {latestPayroll
              ? `${formatMonthYear(latestPayroll.payrollMonth, latestPayroll.payrollYear)} · ${latestPayroll.status}`
              : 'No payroll runs yet'}
          </span>
        </div>
      </div>

      <div className="grid-2">
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Pending Leave Approvals</h2>
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={() => onNavigate('leaves')}
            >
              View All
            </button>
          </div>
          {loading ? (
            <div className="empty-state">Loading leave requests…</div>
          ) : data.pendingLeaves.length === 0 ? (
            <div className="empty-state">No pending leave requests.</div>
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Employee</th>
                    <th>Type</th>
                    <th>Dates</th>
                    <th className="text-right">Action</th>
                  </tr>
                </thead>
                <tbody>
                  {data.pendingLeaves.slice(0, 6).map((leave) => (
                    <tr key={leave.id}>
                      <td>
                        <div>{leave.employeeName}</div>
                        <div className="text-muted mono">{leave.employeeCode}</div>
                      </td>
                      <td>{leave.leaveTypeName}</td>
                      <td>
                        {formatDate(leave.startDate)} – {formatDate(leave.endDate)}
                        <div className="text-muted">{leave.totalDays} day(s)</div>
                      </td>
                      <td className="text-right">
                        <div className="toolbar-group" style={{ justifyContent: 'flex-end' }}>
                          <button
                            type="button"
                            className="btn btn-success btn-sm"
                            onClick={() => handleQuickApprove(leave.id)}
                          >
                            Approve
                          </button>
                          <button
                            type="button"
                            className="btn btn-danger btn-sm"
                            onClick={() => {
                              setRejectTarget(leave)
                              setRejectReason('')
                            }}
                          >
                            Reject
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

        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Recent Payroll Runs</h2>
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={() => onNavigate('payroll')}
            >
              Manage Payroll
            </button>
          </div>
          {loading ? (
            <div className="empty-state">Loading payroll runs…</div>
          ) : data.payrollRuns.length === 0 ? (
            <div className="empty-state">No payroll runs processed yet.</div>
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Period</th>
                    <th>Employees</th>
                    <th>Net Total</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {data.payrollRuns.slice(0, 6).map((run) => (
                    <tr key={run.id}>
                      <td>{formatMonthYear(run.payrollMonth, run.payrollYear)}</td>
                      <td>{run.totalEmployees}</td>
                      <td>{formatCurrency(run.totalNet)}</td>
                      <td>
                        <StatusBadge status={run.status} />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>

      {rejectTarget && (
        <Modal
          title={`Reject Leave (${rejectTarget.employeeName})`}
          onClose={() => setRejectTarget(null)}
          footer={
            <>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => setRejectTarget(null)}
              >
                Cancel
              </button>
              <button
                type="submit"
                form="dash-reject-form"
                className="btn btn-danger"
                disabled={submittingReject}
              >
                {submittingReject ? 'Rejecting…' : 'Confirm Reject'}
              </button>
            </>
          }
        >
          <form id="dash-reject-form" onSubmit={handleQuickReject}>
            <div className="form-field">
              <label className="form-label">Rejection Reason *</label>
              <textarea
                className="textarea"
                required
                maxLength={255}
                placeholder="Provide a reason for rejection…"
                value={rejectReason}
                onChange={(e) => setRejectReason(e.target.value)}
              />
            </div>
          </form>
        </Modal>
      )}
    </>
  )
}
