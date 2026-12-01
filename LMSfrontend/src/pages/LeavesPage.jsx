import { useCallback, useEffect, useState } from 'react'
import { lmsApi } from '../api/lmsApi'
import { PlusIcon } from '../components/Icons'
import Modal from '../components/Modal'
import StatusBadge from '../components/StatusBadge'
import { formatDate } from '../utils/format'

export default function LeavesPage({ notify }) {
  const [tab, setTab] = useState('requests')
  const [employees, setEmployees] = useState([])
  const [leaveTypes, setLeaveTypes] = useState([])
  const [requests, setRequests] = useState([])
  const [statusFilter, setStatusFilter] = useState('')
  const [loading, setLoading] = useState(true)

  // Balances tab state
  const [balanceEmpId, setBalanceEmpId] = useState('')
  const [balanceYear, setBalanceYear] = useState(String(new Date().getFullYear()))
  const [balances, setBalances] = useState([])
  const [empLeaves, setEmpLeaves] = useState([])
  const [loadingBalances, setLoadingBalances] = useState(false)

  // Apply leave modal
  const [applyOpen, setApplyOpen] = useState(false)
  const [applyForm, setApplyForm] = useState({
    employeeId: '',
    leaveTypeId: '',
    startDate: '',
    endDate: '',
    reason: '',
  })
  const [applyError, setApplyError] = useState('')
  const [submittingApply, setSubmittingApply] = useState(false)

  // Reject modal
  const [rejectTarget, setRejectTarget] = useState(null)
  const [rejectReason, setRejectReason] = useState('')
  const [submittingReject, setSubmittingReject] = useState(false)

  // Create leave type modal
  const [typeOpen, setTypeOpen] = useState(false)
  const [typeForm, setTypeForm] = useState({
    name: '',
    description: '',
    isPaid: true,
    maxDaysPerYear: '12',
  })
  const [typeError, setTypeError] = useState('')
  const [submittingType, setSubmittingType] = useState(false)

  const loadBase = useCallback(async () => {
    setLoading(true)
    try {
      const [empList, typeList, reqList] = await Promise.all([
        lmsApi.getEmployees(),
        lmsApi.getLeaveTypes(),
        lmsApi.getLeaves(statusFilter || undefined),
      ])
      setEmployees(empList || [])
      setLeaveTypes(typeList || [])
      setRequests(reqList || [])
      if (empList?.length && !balanceEmpId) {
        setBalanceEmpId(String(empList[0].id))
      }
    } catch (err) {
      notify(err.message, 'error')
    } finally {
      setLoading(false)
    }
  }, [statusFilter, balanceEmpId, notify])

  useEffect(() => {
    let active = true
    Promise.all([
      lmsApi.getEmployees(),
      lmsApi.getLeaveTypes(),
      lmsApi.getLeaves(statusFilter || undefined),
    ])
      .then(([empList, typeList, reqList]) => {
        if (!active) return
        setEmployees(empList || [])
        setLeaveTypes(typeList || [])
        setRequests(reqList || [])
        if (empList?.length && !balanceEmpId) {
          setBalanceEmpId(String(empList[0].id))
        }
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
  }, [statusFilter, balanceEmpId, notify])

  useEffect(() => {
    if (tab !== 'balances' || !balanceEmpId) return
    let active = true
    Promise.all([
      lmsApi.getEmployeeBalances(balanceEmpId, balanceYear || undefined),
      lmsApi.getEmployeeLeaves(balanceEmpId),
    ])
      .then(([bal, hist]) => {
        if (!active) return
        setBalances(bal || [])
        setEmpLeaves(hist || [])
      })
      .catch((err) => {
        if (active) notify(err.message, 'error')
      })
      .finally(() => {
        if (active) setLoadingBalances(false)
      })
    return () => {
      active = false
    }
  }, [tab, balanceEmpId, balanceYear, notify])

  const handleApplyLeave = async (e) => {
    e.preventDefault()
    setSubmittingApply(true)
    setApplyError('')
    try {
      await lmsApi.applyLeave({
        employeeId: Number(applyForm.employeeId),
        leaveTypeId: Number(applyForm.leaveTypeId),
        startDate: applyForm.startDate,
        endDate: applyForm.endDate,
        reason: applyForm.reason.trim() || null,
      })
      notify('Leave request submitted')
      setApplyOpen(false)
      setApplyForm({ employeeId: '', leaveTypeId: '', startDate: '', endDate: '', reason: '' })
      loadBase()
    } catch (err) {
      setApplyError(err.message)
    } finally {
      setSubmittingApply(false)
    }
  }

  const handleApprove = async (id) => {
    try {
      await lmsApi.approveLeave(id)
      notify('Leave request approved')
      loadBase()
    } catch (err) {
      notify(err.message, 'error')
    }
  }

  const handleReject = async (e) => {
    e.preventDefault()
    if (!rejectTarget) return
    setSubmittingReject(true)
    try {
      await lmsApi.rejectLeave(rejectTarget.id, rejectReason.trim())
      notify('Leave request rejected')
      setRejectTarget(null)
      setRejectReason('')
      loadBase()
    } catch (err) {
      notify(err.message, 'error')
    } finally {
      setSubmittingReject(false)
    }
  }

  const handleCreateType = async (e) => {
    e.preventDefault()
    setSubmittingType(true)
    setTypeError('')
    try {
      await lmsApi.createLeaveType({
        name: typeForm.name.trim(),
        description: typeForm.description.trim() || null,
        isPaid: Boolean(typeForm.isPaid),
        maxDaysPerYear: Number(typeForm.maxDaysPerYear),
      })
      notify('Leave type created')
      setTypeOpen(false)
      setTypeForm({ name: '', description: '', isPaid: true, maxDaysPerYear: '12' })
      loadBase()
    } catch (err) {
      setTypeError(err.message)
    } finally {
      setSubmittingType(false)
    }
  }

  return (
    <>
      <div className="toolbar">
        <div className="tabs">
          <button
            type="button"
            className={`tab-btn ${tab === 'requests' ? 'active' : ''}`}
            onClick={() => setTab('requests')}
          >
            Leave Requests
          </button>
          <button
            type="button"
            className={`tab-btn ${tab === 'balances' ? 'active' : ''}`}
            onClick={() => setTab('balances')}
          >
            Employee Balances
          </button>
          <button
            type="button"
            className={`tab-btn ${tab === 'types' ? 'active' : ''}`}
            onClick={() => setTab('types')}
          >
            Leave Types
          </button>
        </div>

        <div className="toolbar-group">
          {tab === 'requests' && (
            <>
              <select
                className="select"
                style={{ width: 150 }}
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
              >
                <option value="">All Statuses</option>
                <option value="PENDING">Pending</option>
                <option value="APPROVED">Approved</option>
                <option value="REJECTED">Rejected</option>
              </select>
              <button
                type="button"
                className="btn btn-primary"
                onClick={() => {
                  setApplyError('')
                  setApplyOpen(true)
                }}
              >
                <PlusIcon size={16} />
                Apply Leave
              </button>
            </>
          )}
          {tab === 'types' && (
            <button
              type="button"
              className="btn btn-primary"
              onClick={() => {
                setTypeError('')
                setTypeOpen(true)
              }}
            >
              <PlusIcon size={16} />
              New Leave Type
            </button>
          )}
        </div>
      </div>

      {tab === 'requests' && (
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Leave Requests ({requests.length})</h2>
          </div>
          {loading ? (
            <div className="empty-state">Loading leave requests…</div>
          ) : requests.length === 0 ? (
            <div className="empty-state">No leave requests found.</div>
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Employee</th>
                    <th>Leave Type</th>
                    <th>Period</th>
                    <th>Reason</th>
                    <th>Status</th>
                    <th className="text-right">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {requests.map((req) => (
                    <tr key={req.id}>
                      <td>
                        <div>
                          <strong>{req.employeeName}</strong>
                        </div>
                        <div className="text-muted mono">{req.employeeCode}</div>
                      </td>
                      <td>
                        <div>{req.leaveTypeName}</div>
                        <StatusBadge
                          status={req.isPaid ? 'PAID' : 'UNPAID'}
                          label={req.isPaid ? 'Paid' : 'Unpaid'}
                        />
                      </td>
                      <td>
                        {formatDate(req.startDate)} – {formatDate(req.endDate)}
                        <div className="text-muted">{req.totalDays} day(s)</div>
                      </td>
                      <td style={{ maxWidth: 240 }}>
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
                              className="btn btn-success btn-sm"
                              onClick={() => handleApprove(req.id)}
                            >
                              Approve
                            </button>
                            <button
                              type="button"
                              className="btn btn-danger btn-sm"
                              onClick={() => {
                                setRejectTarget(req)
                                setRejectReason('')
                              }}
                            >
                              Reject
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
      )}

      {tab === 'balances' && (
        <>
          <div className="card">
            <div className="card-header">
              <h2 className="card-title">Employee Leave Balances</h2>
              <div className="toolbar-group">
                <select
                  className="select"
                  style={{ width: 240 }}
                  value={balanceEmpId}
                  onChange={(e) => setBalanceEmpId(e.target.value)}
                >
                  <option value="">Select employee</option>
                  {employees.map((emp) => (
                    <option key={emp.id} value={emp.id}>
                      {emp.firstName} {emp.lastName} ({emp.employeeCode})
                    </option>
                  ))}
                </select>
                <input
                  type="number"
                  className="input"
                  style={{ width: 100 }}
                  min="2000"
                  max="2100"
                  value={balanceYear}
                  onChange={(e) => setBalanceYear(e.target.value)}
                />
              </div>
            </div>
            {loadingBalances ? (
              <div className="empty-state">Loading balances…</div>
            ) : !balanceEmpId ? (
              <div className="empty-state">Select an employee to view leave balances.</div>
            ) : balances.length === 0 ? (
              <div className="empty-state">No leave balances found for this year.</div>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Leave Type</th>
                      <th>Year</th>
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
                        <td>{b.year}</td>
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

          {balanceEmpId && (
            <div className="card">
              <div className="card-header">
                <h2 className="card-title">Employee Leave History</h2>
              </div>
              {empLeaves.length === 0 ? (
                <div className="empty-state">No leave requests for this employee.</div>
              ) : (
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>Type</th>
                        <th>Dates</th>
                        <th>Days</th>
                        <th>Reason</th>
                        <th>Status</th>
                      </tr>
                    </thead>
                    <tbody>
                      {empLeaves.map((l) => (
                        <tr key={l.id}>
                          <td>{l.leaveTypeName}</td>
                          <td>
                            {formatDate(l.startDate)} – {formatDate(l.endDate)}
                          </td>
                          <td>{l.totalDays}</td>
                          <td>{l.reason || '—'}</td>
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
          )}
        </>
      )}

      {tab === 'types' && (
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Configured Leave Types ({leaveTypes.length})</h2>
          </div>
          {leaveTypes.length === 0 ? (
            <div className="empty-state">No leave types configured yet.</div>
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Name</th>
                    <th>Description</th>
                    <th>Compensation</th>
                    <th>Max Days / Year</th>
                  </tr>
                </thead>
                <tbody>
                  {leaveTypes.map((lt) => (
                    <tr key={lt.id}>
                      <td>
                        <strong>{lt.name}</strong>
                      </td>
                      <td>{lt.description || '—'}</td>
                      <td>
                        <StatusBadge
                          status={lt.isPaid ? 'PAID' : 'UNPAID'}
                          label={lt.isPaid ? 'Paid' : 'Unpaid'}
                        />
                      </td>
                      <td>{lt.maxDaysPerYear} days</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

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
                form="apply-leave-form"
                className="btn btn-primary"
                disabled={submittingApply}
              >
                {submittingApply ? 'Submitting…' : 'Submit Request'}
              </button>
            </>
          }
        >
          <form id="apply-leave-form" className="form-grid" onSubmit={handleApplyLeave}>
            {applyError && <div className="alert alert-error form-field full">{applyError}</div>}
            <div className="form-field">
              <label className="form-label">Employee *</label>
              <select
                className="select"
                required
                value={applyForm.employeeId}
                onChange={(e) => setApplyForm({ ...applyForm, employeeId: e.target.value })}
              >
                <option value="">Select employee</option>
                {employees.map((emp) => (
                  <option key={emp.id} value={emp.id}>
                    {emp.firstName} {emp.lastName} ({emp.employeeCode})
                  </option>
                ))}
              </select>
            </div>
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
                form="reject-leave-form"
                className="btn btn-danger"
                disabled={submittingReject}
              >
                {submittingReject ? 'Rejecting…' : 'Confirm Reject'}
              </button>
            </>
          }
        >
          <form id="reject-leave-form" onSubmit={handleReject}>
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

      {typeOpen && (
        <Modal
          title="Create Leave Type"
          onClose={() => setTypeOpen(false)}
          footer={
            <>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => setTypeOpen(false)}
              >
                Cancel
              </button>
              <button
                type="submit"
                form="leave-type-form"
                className="btn btn-primary"
                disabled={submittingType}
              >
                {submittingType ? 'Creating…' : 'Create Leave Type'}
              </button>
            </>
          }
        >
          <form id="leave-type-form" className="form-grid" onSubmit={handleCreateType}>
            {typeError && <div className="alert alert-error form-field full">{typeError}</div>}
            <div className="form-field">
              <label className="form-label">Name *</label>
              <input
                className="input"
                required
                maxLength={50}
                placeholder="Annual Leave"
                value={typeForm.name}
                onChange={(e) => setTypeForm({ ...typeForm, name: e.target.value })}
              />
            </div>
            <div className="form-field">
              <label className="form-label">Max Days / Year *</label>
              <input
                type="number"
                className="input"
                required
                min="0"
                value={typeForm.maxDaysPerYear}
                onChange={(e) => setTypeForm({ ...typeForm, maxDaysPerYear: e.target.value })}
              />
            </div>
            <div className="form-field full">
              <label className="form-label">Description</label>
              <textarea
                className="textarea"
                value={typeForm.description}
                onChange={(e) => setTypeForm({ ...typeForm, description: e.target.value })}
              />
            </div>
            <div className="form-field full">
              <label className="checkbox-row">
                <input
                  type="checkbox"
                  checked={typeForm.isPaid}
                  onChange={(e) => setTypeForm({ ...typeForm, isPaid: e.target.checked })}
                />
                Paid Leave
              </label>
            </div>
          </form>
        </Modal>
      )}
    </>
  )
}
