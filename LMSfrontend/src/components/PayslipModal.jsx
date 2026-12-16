import Modal from './Modal'
import { DownloadIcon } from './Icons'
import priorityLogo from '../assets/prioritysystems.png'
import { formatCurrency, formatDate, formatMonthYear } from '../utils/format'

function numberToIndianWords(num) {
  const n = Math.round(Number(num) || 0)
  if (n === 0) return 'Rupees Zero Only'
  if (n < 0) return `Minus ${numberToIndianWords(-n)}`

  const units = [
    '',
    'One',
    'Two',
    'Three',
    'Four',
    'Five',
    'Six',
    'Seven',
    'Eight',
    'Nine',
    'Ten',
    'Eleven',
    'Twelve',
    'Thirteen',
    'Fourteen',
    'Fifteen',
    'Sixteen',
    'Seventeen',
    'Eighteen',
    'Nineteen',
  ]
  const tens = ['', '', 'Twenty', 'Thirty', 'Forty', 'Fifty', 'Sixty', 'Seventy', 'Eighty', 'Ninety']

  const convert = (val) => {
    if (val < 20) return units[val]
    if (val < 100) return tens[Math.floor(val / 10)] + (val % 10 ? ` ${units[val % 10]}` : '')
    if (val < 1000) {
      return `${units[Math.floor(val / 100)]} Hundred${val % 100 ? ` ${convert(val % 100)}` : ''}`
    }
    if (val < 100000) {
      return `${convert(Math.floor(val / 1000))} Thousand${val % 1000 ? ` ${convert(val % 1000)}` : ''}`
    }
    if (val < 10000000) {
      return `${convert(Math.floor(val / 100000))} Lakh${val % 100000 ? ` ${convert(val % 100000)}` : ''}`
    }
    return `${convert(Math.floor(val / 10000000))} Crore${val % 10000000 ? ` ${convert(val % 10000000)}` : ''}`
  }

  return `Rupees ${convert(n)} Only`
}

export default function PayslipModal({ payslip, onClose, onDownloadPdf }) {
  if (!payslip) return null

  const payDateValue = payslip.payDate || payslip.generatedAt

  return (
    <Modal
      title={`Payslip ${payslip.payslipNumber}`}
      large
      onClose={onClose}
      footer={
        <>
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => onDownloadPdf(payslip.id, payslip.payslipNumber)}
          >
            <DownloadIcon size={15} />
            Download PDF
          </button>
          <button type="button" className="btn btn-secondary" onClick={onClose}>
            Close
          </button>
        </>
      }
    >
      <div className="payslip-sheet">
        {/* Header */}
        <div className="payslip-header">
          <div className="payslip-brand-group">
            <div className="payslip-logo">
              <img
                src={priorityLogo}
                alt="Priority Systems"
                style={{ height: 64, width: 'auto', objectFit: 'contain' }}
              />
            </div>

            <div className="payslip-company">
              <div className="payslip-company-name">Priority Systems LLP</div>
              <div className="payslip-company-addr">3rd Floor, Damodaran Towers, Tiruppattur – 635601, Tamil Nadu, India</div>
            </div>
          </div>

          <div className="payslip-period-badge">
            <div className="payslip-period-title">Payslip</div>
            <div className="payslip-period-sub">
              For the Month of {formatMonthYear(payslip.payrollMonth, payslip.payrollYear)}
            </div>
          </div>
        </div>

        {/* Employee Details Card */}
        <div className="payslip-emp-card">
          <div className="payslip-emp-col">
            <div className="payslip-emp-name">{payslip.employeeName}</div>
            <div className="payslip-kv">
              <span>Employee ID</span>
              <strong>: {payslip.employeeCode || '—'}</strong>
            </div>
            <div className="payslip-kv">
              <span>Designation</span>
              <strong>: {payslip.designationTitle || '—'}</strong>
            </div>
            <div className="payslip-kv">
              <span>Department</span>
              <strong>: {payslip.departmentName || '—'}</strong>
            </div>
          </div>
        </div>

        {/* Earnings & Deductions */}
        <div className="payslip-tables-grid">
          <div className="payslip-table-box">
            <table>
              <thead>
                <tr>
                  <th>Earnings</th>
                  <th className="text-right">Amount (₹)</th>
                </tr>
              </thead>
              <tbody>
                <tr>
                  <td>Basic Salary</td>
                  <td className="text-right">{formatCurrency(payslip.basicSalary)}</td>
                </tr>
                <tr>
                  <td>HRA</td>
                  <td className="text-right">{formatCurrency(payslip.hra)}</td>
                </tr>
                <tr>
                  <td>Allowances</td>
                  <td className="text-right">{formatCurrency(payslip.allowances)}</td>
                </tr>
              </tbody>
              <tfoot>
                <tr>
                  <td>Total Earnings</td>
                  <td className="text-right">{formatCurrency(payslip.grossSalary)}</td>
                </tr>
              </tfoot>
            </table>
          </div>

          <div className="payslip-table-box">
            <table>
              <thead>
                <tr>
                  <th>Deductions</th>
                  <th className="text-right">Amount (₹)</th>
                </tr>
              </thead>
              <tbody>
                <tr>
                  <td>Standard Deductions</td>
                  <td className="text-right">{formatCurrency(payslip.standardDeductions)}</td>
                </tr>
                <tr>
                  <td>Loss of Pay ({payslip.unpaidLeaveDays || 0} days)</td>
                  <td className="text-right">{formatCurrency(payslip.unpaidLeaveDeduction)}</td>
                </tr>
                <tr>
                  <td>&nbsp;</td>
                  <td className="text-right">&nbsp;</td>
                </tr>
              </tbody>
              <tfoot>
                <tr>
                  <td>Total Deductions</td>
                  <td className="text-right">{formatCurrency(payslip.totalDeductions)}</td>
                </tr>
              </tfoot>
            </table>
          </div>
        </div>

        {/* Net Salary Banner */}
        <div className="payslip-net-banner">
          <div className="payslip-net-label">Net Salary</div>
          <div className="payslip-net-right">
            <div className="payslip-net-amount">{formatCurrency(payslip.netSalary)}</div>
            <div className="payslip-net-words">({numberToIndianWords(payslip.netSalary)})</div>
          </div>
        </div>

        {/* Bottom Info Strip */}
        <div className="payslip-info-strip">
          <div className="payslip-info-item">
            <span>Pay Date</span>
            <strong>{formatDate(payDateValue)}</strong>
          </div>
          <div className="payslip-info-item">
            <span>Payslip No</span>
            <strong>{payslip.payslipNumber}</strong>
          </div>
          <div className="payslip-info-item">
            <span>Payment Mode</span>
            <strong>Bank Transfer</strong>
          </div>
          <div className="payslip-info-item">
            <span>Status</span>
            <strong>Paid</strong>
          </div>
        </div>
      </div>
    </Modal>
  )
}
