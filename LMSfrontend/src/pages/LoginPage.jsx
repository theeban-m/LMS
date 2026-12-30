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

export default function LoginPage() {
  const params = new URLSearchParams(window.location.search)
  const hasOAuthError = params.has('error')

  const handleGoogleLogin = () => {
    window.location.href = '/oauth2/authorization/google'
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

        {hasOAuthError && (
          <div className="alert alert-error">
            Google sign-in failed or was cancelled. Check your Google OAuth2 client configuration
            and try again.
          </div>
        )}

        <p style={{ margin: 0, color: 'var(--text-secondary)', fontSize: 13 }}>
          Sign in with your Google account. New admins will be guided to create an organization
          first; registered employees are automatically routed to their assigned role dashboard.
        </p>

        <div className="oauth-stack">
          <button type="button" className="oauth-btn" onClick={handleGoogleLogin}>
            <GoogleIcon />
            Continue with Google
          </button>
        </div>

        <div className="alert alert-info" style={{ fontSize: 12 }}>
          Requires <code>GOOGLE_CLIENT_ID</code> and <code>GOOGLE_CLIENT_SECRET</code> configured in
          the backend.
        </div>
      </div>
    </div>
  )
}
