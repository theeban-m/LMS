import { useState } from 'react'

function GoogleIcon() {
  return (
    <svg width="18" height="18" viewBox="0 0 24 24" aria-hidden="true">
      <path
        fill="#4285F4"
        d="M23.5 12.3c0-.8-.1-1.6-.2-2.3H12v4.5h6.5c-.3 1.5-1.1 2.8-2.4 3.6v3h3.9c2.3-2.1 3.5-5.2 3.5-8.8Z"
      />
      <path
        fill="#34A853"
        d="M12 24c3.2 0 6-1.1 8-2.9l-3.9-3c-1.1.7-2.5 1.2-4.1 1.2-3.1 0-5.8-2.1-6.7-5H1.3v3.1C3.3 21.4 7.4 24 12 24Z"
      />
      <path
        fill="#FBBC05"
        d="M5.3 14.3c-.2-.7-.4-1.5-.4-2.3s.1-1.6.4-2.3V6.6H1.3C.5 8.2 0 10 0 12s.5 3.8 1.3 5.4l4-3.1Z"
      />
      <path
        fill="#EA4335"
        d="M12 4.8c1.8 0 3.4.6 4.6 1.8l3.5-3.5C18 1.1 15.2 0 12 0 7.4 0 3.3 2.6 1.3 6.6l4 3.1c.9-2.9 3.6-4.9 6.7-4.9Z"
      />
    </svg>
  )
}

function MicrosoftIcon() {
  return (
    <svg width="18" height="18" viewBox="0 0 24 24" aria-hidden="true">
      <rect x="2" y="2" width="9" height="9" fill="#F25022" />
      <rect x="13" y="2" width="9" height="9" fill="#7FBA00" />
      <rect x="2" y="13" width="9" height="9" fill="#00A4EF" />
      <rect x="13" y="13" width="9" height="9" fill="#FFB900" />
    </svg>
  )
}

const SAMPLE_CREDS = {
  EMPLOYEE: {
    email: 'employee@workpulse.local',
    password: 'password123',
  },
  SUPER_ADMIN: {
    email: 'superadmin@workpulse.local',
    password: 'admin123',
  },
}

export default function LoginPage({ employees, onLogin }) {
  const [portalRole, setPortalRole] = useState('EMPLOYEE')
  const [selectedEmpId, setSelectedEmpId] = useState(
    employees[0]?.id ? String(employees[0].id) : '',
  )
  const [email, setEmail] = useState(SAMPLE_CREDS.EMPLOYEE.email)
  const [password, setPassword] = useState(SAMPLE_CREDS.EMPLOYEE.password)
  const [error, setError] = useState('')

  const resolvedEmployee =
    employees.find((e) => String(e.id) === String(selectedEmpId)) || employees[0] || null

  const switchPortal = (nextRole) => {
    setPortalRole(nextRole)
    setError('')
    setEmail(
      nextRole === 'EMPLOYEE' && resolvedEmployee?.email
        ? resolvedEmployee.email
        : SAMPLE_CREDS[nextRole].email,
    )
    setPassword(SAMPLE_CREDS[nextRole].password)
  }

  const handleEmployeeSelect = (empId) => {
    setSelectedEmpId(empId)
    const emp = employees.find((e) => String(e.id) === String(empId))
    if (emp?.email) {
      setEmail(emp.email)
    }
  }

  const signIn = (providerLabel) => {
    if (portalRole === 'SUPER_ADMIN') {
      onLogin({
        role: 'SUPER_ADMIN',
        userName: 'Super Admin',
        email: email.trim() || SAMPLE_CREDS.SUPER_ADMIN.email,
        provider: providerLabel,
        employeeId: null,
      })
      return
    }

    const emp = resolvedEmployee
    onLogin({
      role: 'EMPLOYEE',
      userName: emp ? `${emp.firstName} ${emp.lastName}` : 'Sample Employee',
      email: emp?.email || email.trim() || SAMPLE_CREDS.EMPLOYEE.email,
      provider: providerLabel,
      employeeId: emp?.id || null,
    })
  }

  const handleSubmit = (e) => {
    e.preventDefault()
    if (!email.trim() || !password.trim()) {
      setError('Please enter both email and password.')
      return
    }
    setError('')
    signIn('Email Login')
  }

  return (
    <div className="login-page">
      <div className="login-card">
        <div className="login-brand">
          <div className="brand-mark">WP</div>
          <div>
            <h1 className="login-title">WorkPulse LMS</h1>
            <p className="login-subtitle">Leave &amp; Payroll Management</p>
          </div>
        </div>

        <div className="login-role-tabs" role="tablist" aria-label="Select login portal">
          <button
            type="button"
            role="tab"
            aria-selected={portalRole === 'EMPLOYEE'}
            className={`login-role-tab ${portalRole === 'EMPLOYEE' ? 'active' : ''}`}
            onClick={() => switchPortal('EMPLOYEE')}
          >
            Employee Login
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={portalRole === 'SUPER_ADMIN'}
            className={`login-role-tab ${portalRole === 'SUPER_ADMIN' ? 'active' : ''}`}
            onClick={() => switchPortal('SUPER_ADMIN')}
          >
            Super Admin Login
          </button>
        </div>

        <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {error && <div className="alert alert-error">{error}</div>}

          {portalRole === 'EMPLOYEE' && employees.length > 0 && (
            <div className="form-field">
              <label className="form-label">Employee Account</label>
              <select
                className="select"
                value={selectedEmpId || String(employees[0].id)}
                onChange={(e) => handleEmployeeSelect(e.target.value)}
              >
                {employees.map((emp) => (
                  <option key={emp.id} value={emp.id}>
                    {emp.firstName} {emp.lastName} ({emp.employeeCode})
                  </option>
                ))}
              </select>
            </div>
          )}

          <div className="form-field">
            <label className="form-label">Email</label>
            <input
              type="email"
              className="input"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />
          </div>

          <div className="form-field">
            <label className="form-label">Password</label>
            <input
              type="password"
              className="input"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
          </div>

          <button
            type="submit"
            className="btn btn-primary"
            style={{ width: '100%', padding: '10px 14px' }}
          >
            Sign in as {portalRole === 'SUPER_ADMIN' ? 'Super Admin' : 'Employee'}
          </button>
        </form>

        <div className="oauth-divider">or continue with OAuth</div>

        <div className="oauth-stack">
          <button type="button" className="oauth-btn" onClick={() => signIn('Google OAuth')}>
            <GoogleIcon />
            Continue with Google
          </button>
          <button type="button" className="oauth-btn" onClick={() => signIn('Microsoft OAuth')}>
            <MicrosoftIcon />
            Continue with Microsoft
          </button>
        </div>

        <div className="alert alert-info" style={{ fontSize: 12 }}>
          Sample {portalRole === 'SUPER_ADMIN' ? 'Super Admin' : 'Employee'} credentials are
          pre-filled for quick testing.
        </div>
      </div>
    </div>
  )
}
