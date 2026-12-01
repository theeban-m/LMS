import { useCallback, useEffect, useState } from 'react'
import { lmsApi } from '../api/lmsApi'
import { PlusIcon } from '../components/Icons'
import Modal from '../components/Modal'
import StatusBadge from '../components/StatusBadge'
import { formatCurrency, formatDate, formatMonthYear } from '../utils/format'

export default function EmployeeDashboardPage({ employee, onNavigate, notify }) {
  const [loading, setLoading] = useState(true)
  const [balances, setBalances] = useState([])
  const [leaves, setLeaves] = useState([])
  const [leaveTypes, setLeaveTypes] = useState([])
  const [salary, setSalary] = useState(null)
  const [payslips, setPayslips] = useState([])

  const [applyOpen, setApplyOpen] = useState(false)
  const [applyForm, setApplyForm] = useState({
    leaveTypeId: '',
    startDate: '',
    endDate: '',
    reason: '',
  })
  const [applyError, setApplyError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const refreshData = useCallback(async (empId) => {
    const year = new Date().getFullYear()
    const [balRes, leaveRes, typesRes, salaryRes, payslipRes] = await Promise.allSettled([
      lmsApi.getEmployeeBalances(empId, year),
      lmsApi.getEmployeeLeaves(empId),
      lmsApi.getLeaveTypes(),
      lmsApi.getActiveSalary(empId),
      lmsApi.getEmployeePayslips(empId),
    ])
    setBalances(balRes.status === 'fulfilled' ? balRes.value || [] : [])
    setLeaves(leaveRes.status === 'fulfilled' ? leaveRes.value || [] : [])
    setLeaveTypes(typesRes.status === 'fulfilled' ? typesRes.value || [] : [])
    setSalary(salaryRes.status === 'fulfilled' ? salaryRes.value : null)
    setPayslips(payslipRes.status === 'fulfilled' ? payslipRes.value || [] : [])
  }, [])

  useEffect(() => {
    if (!employee?.id) return
    let active = true
    const year = new Date().getFullYear()
    Promise.allSettled([
      lmsApi.getEmployeeBalances(employee.id, year),
      lmsApi.getEmployeeLeaves(employee.id),
      lmsApi.getLeaveTypes(),
      lmsApi.getActiveSalary(employee.id),
      lmsApi.getEmployeePayslips(employee.id),
    ]).then(([balRes, leaveRes, typesRes, salaryRes, payslipRes]) => {
      if (!active) return
      setBalances(balRes.status === 'fulfilled' ? balRes.value || [] : [])
      setLeaves(leaveRes.status === 'fulfilled' ? leaveRes.value || [] : [])
      setLeaveTypes(typesRes.status === 'fulfilled' ? typesRes.value || [] : [])
      setSalary(salaryRes.status === 'fulfilled' ? salaryRes.value : null)
      setPayslips(payslipRes.status === 'fulfilled' ? payslipRes.value || [] : [])
      setLoading(false)
    })
    return () => {
      active = false
    }
  }, [employee?.id])

  if (!employee) {
    return (
      <div className="card">
        <div className="empty-state">
          No employee selected. Create an employee in Super Admin mode first.
        </div>
      </div>
    )
  }

  const totalRemainingDays = balances.reduce((sum, b) => sum + Number(b.balanceDays || 0), 0)
  const pendingCount = leaves.filter((l) => l.status === 'PENDING').length
  const latestPayslip = payslips[0] || null

  const handleApplyLeave = async (e) => {
    e.preventDefault()
    setSubmitting(true)
    setApplyError('')
    try {
      await lmsApi.applyLeave({
        employeeId: employee.id,
        leaveTypeId: Number(applyForm.leaveTypeId),
        startDate: applyForm.startDate,
        endDate: applyForm.endDate,
        reason: applyForm.reason.trim() || null,
      })
      notify('Leave request submitted')
      setApplyOpen(false)
      setApplyForm({ leaveTypeId: '', startDate: '', endDate: '', reason: '' })
      await refreshData(employee.id)
    } catch (err) {
      setApplyError(err.message)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <>
      <div className="card">
        <div className="card-body toolbar">
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
              <h2 style={{ margin: 0, fontSize: 18 }}>
                Welcome, {employee.firstName} {employee.lastName}
              </h2>
              <StatusBadge status={employee.status} />
            </div>
            <div className="text-muted" style={{ marginTop: 4 }}>
              <span className="mono">{employee.employeeCode}</span> ·{' '}
              {employee.departmentName || 'No Department'} ·{' '}
              {employee.designationTitle || 'No Designation'} · Joined{' '}
              {formatDate(employee.joiningDate)}
            </div>
          </div>
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => {
              setApplyError('')
              setApplyOpen(true)
            }}
          >
            <PlusIcon size={16} />
            Apply for Leave
          </button>
        </div>
      </div>

      <div className="stats-grid">
        <div className="stat-card">
          <span className="stat-label">Remaining Leave Days</span>
          <span className="stat-value">{loading ? '—' : totalRemainingDays}</span>
          <span className="stat-hint">Across {balances.length} leave types this year</span>
        </div>
        <div className="stat-card">
          <span className="stat-label">Pending Requests</span>
          <span className="stat-value">{loading ? '—' : pendingCount}</span>
          <span className="stat-hint">Awaiting Super Admin review</span>
        </div>
        <div className="stat-card">
          <span className="stat-label">Current Net Salary</span>
          <span className="stat-value">
            {loading ? '—' : salary ? formatCurrency(salary.netSalary) : 'Not Set'}
          </span>
          <span className="stat-hint">
            {salary ? `Gross ${formatCurrency(salary.grossSalary)}` : 'No active salary record'}
          </span>
        </div>
        <div className="stat-card">
          <span className="stat-label">Latest Payslip</span>
          <span className="stat-value">
            {loading ? '—' : latestPayslip ? formatCurrency(latestPayslip.netSalary) : 'None'}
          </span>
          <span className="stat-hint">
            {latestPayslip
              ? formatMonthYear(latestPayslip.payrollMonth, latestPayslip.payrollYear)
              : 'No payslips generated yet'}
          </span>
        </div>
      </div>

      <div className="grid-2">
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">My Leave Balances ({new Date().getFullYear()})</h2>
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={() => onNavigate('my-leaves')}
            >
              Manage Leaves
            </button>
          </div>
          {loading ? (
            <div className="empty-state">Loading balances…</div>
          ) : balances.length === 0 ? (
            <div className="empty-state">No leave balances available.</div>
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
            <h2 className="card-title">My Recent Leave Requests</h2>
            <button
              type="button"
              className="btn btn-secondary btn-sm"
              onClick={() => onNavigate('my-leaves')}
            >
              View All
            </button>
          </div>
          {loading ? (
            <div className="empty-state">Loading requests…</div>
          ) : leaves.length === 0 ? (
            <div className="empty-state">You have not applied for any leaves yet.</div>
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Type</th>
                    <th>Dates</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {leaves.slice(0, 6).map((l) => (
                    <tr key={l.id}>
                      <td>
                        <div>{l.leaveTypeName}</div>
                        {l.rejectionReason && (
                          <div className="text-muted" style={{ color: 'var(--danger)' }}>
                            Reason: {l.rejectionReason}
                          </div>
                        )}
                      </td>
                      <td>
                        {formatDate(l.startDate)} – {formatDate(l.endDate)}
                        <div className="text-muted">{l.totalDays} day(s)</div>
                      </td>
                      <td>
                        <StatusBadge status={l.status} />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>

      {applyOpen && (
        <Modal
          title="Apply for Leave"
          onClose={() => setApplyOpen(false)}
          footer={
            <>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => setApplyOpen(false)}
              >
                Cancel
              </button>
              <button
                type="submit"
                form="emp-dash-apply-form"
                className="btn btn-primary"
                disabled={submitting}
              >
                {submitting ? 'Submitting…' : 'Submit Request'}
              </button>
            </>
          }
        >
          <form id="emp-dash-apply-form" className="form-grid" onSubmit={handleApplyLeave}>
            {applyError && <div className="alert alert-error form-field full">{applyError}</div>}
            <div className="form-field full">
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
            <div className="form-field full">
              <label className="form-label">Reason</label>
              <textarea
                className="textarea"
                maxLength={255}
                placeholder="Reason for leave…"
                value={applyForm.reason}
                onChange={(e) => setApplyForm({ ...applyForm, reason: e.target.value })}
              />
            </div>
          </form>
        </Modal>
      )}
    </>
  )
}
