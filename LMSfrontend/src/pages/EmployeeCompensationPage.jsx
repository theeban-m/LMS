import { useEffect, useState } from 'react'
import { lmsApi } from '../api/lmsApi'
import { DownloadIcon } from '../components/Icons'
import PayslipModal from '../components/PayslipModal'
import { formatCurrency, formatDateTime, formatMonthYear } from '../utils/format'

export default function EmployeeCompensationPage({ employee, notify }) {
  const [loading, setLoading] = useState(true)
  const [activeSalary, setActiveSalary] = useState(null)
  const [payslips, setPayslips] = useState([])
  const [selectedPayslip, setSelectedPayslip] = useState(null)

  useEffect(() => {
    if (!employee?.id) return
    let active = true
    Promise.allSettled([
      lmsApi.getActiveSalary(employee.id),
      lmsApi.getEmployeePayslips(employee.id),
    ]).then(([salRes, psRes]) => {
      if (!active) return
      setActiveSalary(salRes.status === 'fulfilled' ? salRes.value : null)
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
                  {activeSalary.name || `Salary #${activeSalary.id}`}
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

      <PayslipModal
        payslip={selectedPayslip}
        onClose={() => setSelectedPayslip(null)}
        onDownloadPdf={handleDownloadPdf}
      />
    </>
  )
}
