import { useCallback, useEffect, useState } from 'react'
import { lmsApi } from '../api/lmsApi'
import { DownloadIcon, PlusIcon } from '../components/Icons'
import Modal from '../components/Modal'
import StatusBadge from '../components/StatusBadge'
import { formatCurrency, formatDateTime, formatMonthYear } from '../utils/format'

export default function PayrollPage({ notify }) {
  const [tab, setTab] = useState('runs')
  const [runs, setRuns] = useState([])
  const [employees, setEmployees] = useState([])
  const [loading, setLoading] = useState(true)

  // Process payroll modal
  const now = new Date()
  const [processOpen, setProcessOpen] = useState(false)
  const [processForm, setProcessForm] = useState({
    payrollMonth: String(now.getMonth() + 1),
    payrollYear: String(now.getFullYear()),
  })
  const [processError, setProcessError] = useState('')
  const [processing, setProcessing] = useState(false)

  // Run detail modal
  const [runDetail, setRunDetail] = useState(null)
  const [loadingDetail, setLoadingDetail] = useState(false)

  // Approve payroll modal
  const [approveTarget, setApproveTarget] = useState(null)
  const [approvedBy, setApprovedBy] = useState('HR Admin')
  const [approving, setApproving] = useState(false)

  // Payslips tab
  const [payslipEmpId, setPayslipEmpId] = useState('')
  const [payslips, setPayslips] = useState([])
  const [loadingPayslips, setLoadingPayslips] = useState(false)
  const [selectedPayslip, setSelectedPayslip] = useState(null)

  const loadRunsAndEmployees = useCallback(async () => {
    setLoading(true)
    try {
      const [runList, empList] = await Promise.all([
        lmsApi.getPayrollRuns(),
        lmsApi.getEmployees(),
      ])
      setRuns(runList || [])
      setEmployees(empList || [])
      if (empList?.length && !payslipEmpId) {
        setPayslipEmpId(String(empList[0].id))
      }
    } catch (err) {
      notify(err.message, 'error')
    } finally {
      setLoading(false)
    }
  }, [payslipEmpId, notify])

  useEffect(() => {
    let active = true
    Promise.all([lmsApi.getPayrollRuns(), lmsApi.getEmployees()])
      .then(([runList, empList]) => {
        if (!active) return
        setRuns(runList || [])
        setEmployees(empList || [])
        if (empList?.length && !payslipEmpId) {
          setPayslipEmpId(String(empList[0].id))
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
  }, [payslipEmpId, notify])

  useEffect(() => {
    if (tab !== 'payslips' || !payslipEmpId) return
    let active = true
    lmsApi
      .getEmployeePayslips(payslipEmpId)
      .then((list) => {
        if (active) setPayslips(list || [])
      })
      .catch((err) => {
        if (active) notify(err.message, 'error')
      })
      .finally(() => {
        if (active) setLoadingPayslips(false)
      })
    return () => {
      active = false
    }
  }, [tab, payslipEmpId, notify])

  const handleProcessPayroll = async (e) => {
    e.preventDefault()
    setProcessing(true)
    setProcessError('')
    try {
      const detail = await lmsApi.processPayroll({
        payrollMonth: Number(processForm.payrollMonth),
        payrollYear: Number(processForm.payrollYear),
      })
      notify('Payroll processed successfully')
      setProcessOpen(false)
      await loadRunsAndEmployees()
      if (detail) setRunDetail(detail)
    } catch (err) {
      setProcessError(err.message)
    } finally {
      setProcessing(false)
    }
  }

  const openRunDetails = async (id) => {
    setLoadingDetail(true)
    try {
      const detail = await lmsApi.getPayrollRunById(id)
      setRunDetail(detail)
    } catch (err) {
      notify(err.message, 'error')
    } finally {
      setLoadingDetail(false)
    }
  }

  const handleApprovePayroll = async (e) => {
    e.preventDefault()
    if (!approveTarget) return
    setApproving(true)
    try {
      await lmsApi.approvePayroll(approveTarget.id, approvedBy.trim())
      notify('Payroll approved and payslips generated')
      setApproveTarget(null)
      setRunDetail(null)
      loadRunsAndEmployees()
    } catch (err) {
      notify(err.message, 'error')
    } finally {
      setApproving(false)
    }
  }

  const openPayslipDetail = async (id) => {
    try {
      const detail = await lmsApi.getPayslipById(id)
      setSelectedPayslip(detail)
    } catch (err) {
      notify(err.message, 'error')
    }
  }

  const handleDownloadPdf = async (id, payslipNumber) => {
    try {
      await lmsApi.downloadPayslipPdf(id, payslipNumber)
    } catch (err) {
      notify(err.message, 'error')
    }
  }

  return (
    <>
      <div className="toolbar">
        <div className="tabs">
          <button
            type="button"
            className={`tab-btn ${tab === 'runs' ? 'active' : ''}`}
            onClick={() => setTab('runs')}
          >
            Payroll Runs
          </button>
          <button
            type="button"
            className={`tab-btn ${tab === 'payslips' ? 'active' : ''}`}
            onClick={() => setTab('payslips')}
          >
            Employee Payslips
          </button>
        </div>

        {tab === 'runs' && (
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => {
              setProcessError('')
              setProcessOpen(true)
            }}
          >
            <PlusIcon size={16} />
            Process Monthly Payroll
          </button>
        )}
      </div>

      {tab === 'runs' && (
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Payroll Runs History ({runs.length})</h2>
          </div>
          {loading ? (
            <div className="empty-state">Loading payroll runs…</div>
          ) : runs.length === 0 ? (
            <div className="empty-state">No payroll runs processed yet.</div>
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Period</th>
                    <th>Employees</th>
                    <th>Total Gross</th>
                    <th>Total Deductions</th>
                    <th>Total Net</th>
                    <th>Status</th>
                    <th>Approved By</th>
                    <th className="text-right">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {runs.map((run) => (
                    <tr key={run.id}>
                      <td>
                        <strong>{formatMonthYear(run.payrollMonth, run.payrollYear)}</strong>
                        <div className="text-muted">
                          Processed {formatDateTime(run.processedAt)}
                        </div>
                      </td>
                      <td>{run.totalEmployees}</td>
                      <td>{formatCurrency(run.totalGross)}</td>
                      <td>{formatCurrency(run.totalDeductions)}</td>
                      <td>
                        <strong>{formatCurrency(run.totalNet)}</strong>
                      </td>
                      <td>
                        <StatusBadge status={run.status} />
                      </td>
                      <td>{run.approvedBy || '—'}</td>
                      <td className="text-right">
                        <div className="toolbar-group" style={{ justifyContent: 'flex-end' }}>
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            onClick={() => openRunDetails(run.id)}
                            disabled={loadingDetail}
                          >
                            Breakdown
                          </button>
                          {run.status !== 'APPROVED' && (
                            <button
                              type="button"
                              className="btn btn-success btn-sm"
                              onClick={() => setApproveTarget(run)}
                            >
                              Approve
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {tab === 'payslips' && (
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Employee Payslips</h2>
            <select
              className="select"
              style={{ width: 260 }}
              value={payslipEmpId}
              onChange={(e) => setPayslipEmpId(e.target.value)}
            >
              <option value="">Select employee</option>
              {employees.map((emp) => (
                <option key={emp.id} value={emp.id}>
                  {emp.firstName} {emp.lastName} ({emp.employeeCode})
                </option>
              ))}
            </select>
          </div>
          {loadingPayslips ? (
            <div className="empty-state">Loading payslips…</div>
          ) : !payslipEmpId ? (
            <div className="empty-state">Select an employee to view payslips.</div>
          ) : payslips.length === 0 ? (
            <div className="empty-state">
              No payslips generated for this employee yet. Approve a payroll run first.
            </div>
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Payslip #</th>
                    <th>Period</th>
                    <th>Gross</th>
                    <th>Deductions</th>
                    <th>Net Pay</th>
                    <th>Generated</th>
                    <th className="text-right">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {payslips.map((ps) => (
                    <tr key={ps.id}>
                      <td className="mono">{ps.payslipNumber}</td>
                      <td>{formatMonthYear(ps.payrollMonth, ps.payrollYear)}</td>
                      <td>{formatCurrency(ps.grossSalary)}</td>
                      <td>{formatCurrency(ps.totalDeductions)}</td>
                      <td>
                        <strong>{formatCurrency(ps.netSalary)}</strong>
                      </td>
                      <td>{formatDateTime(ps.generatedAt)}</td>
                      <td className="text-right">
                        <div className="toolbar-group" style={{ justifyContent: 'flex-end' }}>
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            onClick={() => openPayslipDetail(ps.id)}
                          >
                            View
                          </button>
                          <button
                            type="button"
                            className="btn btn-primary btn-sm"
                            onClick={() => handleDownloadPdf(ps.id, ps.payslipNumber)}
                          >
                            <DownloadIcon size={14} />
                            PDF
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
      )}

      {processOpen && (
        <Modal
          title="Process Monthly Payroll"
          onClose={() => setProcessOpen(false)}
          footer={
            <>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => setProcessOpen(false)}
              >
                Cancel
              </button>
              <button
                type="submit"
                form="process-payroll-form"
                className="btn btn-primary"
                disabled={processing}
              >
                {processing ? 'Processing…' : 'Process Payroll'}
              </button>
            </>
          }
        >
          <form id="process-payroll-form" className="form-grid" onSubmit={handleProcessPayroll}>
            {processError && (
              <div className="alert alert-error form-field full">{processError}</div>
            )}
            <div className="form-field">
              <label className="form-label">Month (1–12) *</label>
              <input
                type="number"
                min="1"
                max="12"
                className="input"
                required
                value={processForm.payrollMonth}
                onChange={(e) =>
                  setProcessForm({ ...processForm, payrollMonth: e.target.value })
                }
              />
            </div>
            <div className="form-field">
              <label className="form-label">Year *</label>
              <input
                type="number"
                min="2000"
                max="2100"
                className="input"
                required
                value={processForm.payrollYear}
                onChange={(e) =>
                  setProcessForm({ ...processForm, payrollYear: e.target.value })
                }
              />
            </div>
          </form>
        </Modal>
      )}

      {runDetail && (
        <Modal
          title={`Payroll Breakdown — ${formatMonthYear(
            runDetail.payrollRun?.payrollMonth,
            runDetail.payrollRun?.payrollYear,
          )}`}
          large
          onClose={() => setRunDetail(null)}
          footer={
            <>
              {runDetail.payrollRun?.status !== 'APPROVED' && (
                <button
                  type="button"
                  className="btn btn-success"
                  onClick={() => setApproveTarget(runDetail.payrollRun)}
                >
                  Approve & Generate Payslips
                </button>
              )}
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => setRunDetail(null)}
              >
                Close
              </button>
            </>
          }
        >
          <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
            <div className="stats-grid">
              <div className="stat-card">
                <span className="stat-label">Employees</span>
                <span className="stat-value">{runDetail.payrollRun?.totalEmployees}</span>
              </div>
              <div className="stat-card">
                <span className="stat-label">Total Gross</span>
                <span className="stat-value">
                  {formatCurrency(runDetail.payrollRun?.totalGross)}
                </span>
              </div>
              <div className="stat-card">
                <span className="stat-label">Total Deductions</span>
                <span className="stat-value">
                  {formatCurrency(runDetail.payrollRun?.totalDeductions)}
                </span>
              </div>
              <div className="stat-card">
                <span className="stat-label">Total Net</span>
                <span className="stat-value">
                  {formatCurrency(runDetail.payrollRun?.totalNet)}
                </span>
              </div>
            </div>

            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Employee</th>
                    <th>Gross</th>
                    <th>Unpaid Leave</th>
                    <th>Std. Deductions</th>
                    <th>Total Deductions</th>
                    <th>Net Salary</th>
                  </tr>
                </thead>
                <tbody>
                  {(runDetail.employeePayrollDetails || []).map((row) => (
                    <tr key={row.id}>
                      <td>
                        <div>
                          <strong>{row.employeeName}</strong>
                        </div>
                        <div className="text-muted mono">{row.employeeCode}</div>
                      </td>
                      <td>{formatCurrency(row.grossSalary)}</td>
                      <td>
                        {row.unpaidLeaveDays} day(s)
                        <div className="text-muted">
                          {formatCurrency(row.unpaidLeaveDeduction)}
                        </div>
                      </td>
                      <td>{formatCurrency(row.standardDeductions)}</td>
                      <td>{formatCurrency(row.totalDeductions)}</td>
                      <td>
                        <strong>{formatCurrency(row.netSalary)}</strong>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </Modal>
      )}

      {approveTarget && (
        <Modal
          title={`Approve Payroll (${formatMonthYear(
            approveTarget.payrollMonth,
            approveTarget.payrollYear,
          )})`}
          onClose={() => setApproveTarget(null)}
          footer={
            <>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => setApproveTarget(null)}
              >
                Cancel
              </button>
              <button
                type="submit"
                form="approve-payroll-form"
                className="btn btn-success"
                disabled={approving}
              >
                {approving ? 'Approving…' : 'Approve & Generate Payslips'}
              </button>
            </>
          }
        >
          <form id="approve-payroll-form" onSubmit={handleApprovePayroll}>
            <div className="form-field">
              <label className="form-label">Approved By *</label>
              <input
                className="input"
                required
                placeholder="HR Admin"
                value={approvedBy}
                onChange={(e) => setApprovedBy(e.target.value)}
              />
            </div>
          </form>
        </Modal>
      )}

      {selectedPayslip && (
        <Modal
          title={`Payslip ${selectedPayslip.payslipNumber}`}
          onClose={() => setSelectedPayslip(null)}
          footer={
            <>
              <button
                type="button"
                className="btn btn-primary"
                onClick={() =>
                  handleDownloadPdf(selectedPayslip.id, selectedPayslip.payslipNumber)
                }
              >
                <DownloadIcon size={15} />
                Download PDF
              </button>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => setSelectedPayslip(null)}
              >
                Close
              </button>
            </>
          }
        >
          <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            <div>
              <strong>{selectedPayslip.employeeName}</strong> ({selectedPayslip.employeeCode})
              <div className="text-muted">
                {selectedPayslip.departmentName || '—'} ·{' '}
                {selectedPayslip.designationTitle || '—'}
              </div>
              <div className="text-muted">
                Period: {formatMonthYear(selectedPayslip.payrollMonth, selectedPayslip.payrollYear)}
              </div>
            </div>
            <table>
              <tbody>
                <tr>
                  <td>Basic Salary</td>
                  <td className="text-right">{formatCurrency(selectedPayslip.basicSalary)}</td>
                </tr>
                <tr>
                  <td>HRA</td>
                  <td className="text-right">{formatCurrency(selectedPayslip.hra)}</td>
                </tr>
                <tr>
                  <td>Allowances</td>
                  <td className="text-right">{formatCurrency(selectedPayslip.allowances)}</td>
                </tr>
                <tr>
                  <td>
                    <strong>Gross Salary</strong>
                  </td>
                  <td className="text-right">
                    <strong>{formatCurrency(selectedPayslip.grossSalary)}</strong>
                  </td>
                </tr>
                <tr>
                  <td>Unpaid Leave ({selectedPayslip.unpaidLeaveDays} days)</td>
                  <td className="text-right">
                    -{formatCurrency(selectedPayslip.unpaidLeaveDeduction)}
                  </td>
                </tr>
                <tr>
                  <td>Standard Deductions</td>
                  <td className="text-right">
                    -{formatCurrency(selectedPayslip.standardDeductions)}
                  </td>
                </tr>
                <tr>
                  <td>
                    <strong>Net Salary</strong>
                  </td>
                  <td className="text-right" style={{ color: 'var(--success)' }}>
                    <strong>{formatCurrency(selectedPayslip.netSalary)}</strong>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </Modal>
      )}
    </>
  )
}
