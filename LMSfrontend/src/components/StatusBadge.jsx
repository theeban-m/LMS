const TONE_MAP = {
  ACTIVE: 'badge-success',
  APPROVED: 'badge-success',
  PAID: 'badge-success',
  PENDING: 'badge-warning',
  PROCESSED: 'badge-info',
  DRAFT: 'badge-neutral',
  INACTIVE: 'badge-neutral',
  UNPAID: 'badge-neutral',
  REJECTED: 'badge-danger',
  TERMINATED: 'badge-danger',
}

export default function StatusBadge({ status, label }) {
  const key = String(status || '').toUpperCase()
  const cls = TONE_MAP[key] || 'badge-neutral'
  return <span className={`badge ${cls}`}>{label || key || '—'}</span>
}
