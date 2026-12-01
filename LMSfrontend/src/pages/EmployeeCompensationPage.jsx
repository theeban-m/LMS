import { useEffect, useState } from 'react'
import { lmsApi } from '../api/lmsApi'
import { DownloadIcon } from '../components/Icons'
import Modal from '../components/Modal'
import StatusBadge from '../components/StatusBadge'
import { formatCurrency, formatDate, formatDateTime, formatMonthYear } from '../utils/format'

export default function EmployeeCompensationPage({ employee, notify }) {
  const [loading, setLoading] = useState(true)
  const [activeSalary, setActiveSalary] = useState(null)
  const [salaryHistory, setSalaryHistory] = useState([])
  const [payslips, setPayslips] = useState([])
  const [selectedPayslip, setSelectedPayslip] = useState(null)

  useEffect(() => {
    if (!employee?.id) return
    let active = true
    Promise.allSettled([
      lmsApi.getActiveSalary(employee.id),
      lmsApi.getSalaryHistory(employee.id),
      lmsApi.getEmployeePayslips(employee.id),
    ]).then(([salRes, histRes, psRes]) => {
      if (!active) return
      setActiveSalary(salRes.status === 'fulfilled' ? salRes.value : null)
      setSalaryHistory(histRes.status === 'fulfilled' ? histRes.value || [] : [])
      setPayslips(psRes.status === 'fulfilled' ? psRes.value || [] : [])
      setLoading(false)
    })
    return () => {
      active = false
    }
  }, [employee?.id])

  if (!employee) {
    return (
      <div className="card">
        <div className="empty-state">No employee selected.</div>
      </div>
    )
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
      <div className="card">
        <div className="card-header">
          <h2 className="card-title">My Active Salary Structure</h2>
        </div>
        {loading ? (
          <div className="empty-state">Loading salary…</div>
        ) : !activeSalary ? (
          <div className="empty-state">No active salary structure assigned yet.</div>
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
                  Effective {formatDate(activeSalary.effectiveFrom)}
                </span>
              </div>
            </div>
          </div>
        )}
      </div>

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">My Payslips ({payslips.length})</h2>
        </div>
        {loading ? (
          <div className="empty-state">Loading payslips…</div>
        ) : payslips.length === 0 ? (
          <div className="empty-state">No payslips generated yet.</div>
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

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Salary Revision History ({salaryHistory.length})</h2>
        </div>
        {loading ? (
          <div className="empty-state">Loading history…</div>
        ) : salaryHistory.length === 0 ? (
          <div className="empty-state">No salary revisions recorded.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Effective Period</th>
                  <th>Gross</th>
                  <th>Deductions</th>
                  <th>Net</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {salaryHistory.map((item) => (
                  <tr key={item.id}>
                    <td>
                      {formatDate(item.effectiveFrom)}
                      {item.effectiveTo ? ` – ${formatDate(item.effectiveTo)}` : ' – Present'}
                    </td>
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
