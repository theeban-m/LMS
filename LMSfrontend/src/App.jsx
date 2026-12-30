import { useCallback, useEffect, useState } from 'react'
import { lmsApi, setUnauthorizedHandler } from './api/lmsApi'
import {
  BuildingIcon,
  CalendarIcon,
  DashboardIcon,
  MenuIcon,
  ReceiptIcon,
  UsersIcon,
  WalletIcon,
} from './components/Icons'
import ToastContainer from './components/Toast'
import DashboardPage from './pages/DashboardPage'
import DepartmentsPage from './pages/DepartmentsPage'
import EmployeeCompensationPage from './pages/EmployeeCompensationPage'
import EmployeeDashboardPage from './pages/EmployeeDashboardPage'
import EmployeeLeavesPage from './pages/EmployeeLeavesPage'
import EmployeesPage from './pages/EmployeesPage'
import LeavesPage from './pages/LeavesPage'
import LoginPage from './pages/LoginPage'
import OrganizationSetupPage from './pages/OrganizationSetupPage'
import OrganizationsPage from './pages/OrganizationsPage'
import PayrollPage from './pages/PayrollPage'
import SalariesPage from './pages/SalariesPage'

const SUPER_ADMIN_NAV = [
  {
    id: 'dashboard',
    label: 'Admin Dashboard',
    subtitle: 'Workforce overview, pending leave approvals, and payroll summary',
    Icon: DashboardIcon,
  },
  {
    id: 'employees',
    label: 'Employees',
    subtitle: 'Manage employee profiles, roles, departments, and status',
    Icon: UsersIcon,
  },
  {
    id: 'departments',
    label: 'Departments',
    subtitle: 'Organize departments and job designations',
    Icon: BuildingIcon,
  },
  {
    id: 'organizations',
    label: 'Organizations',
    subtitle: 'View and create organizations',
    Icon: BuildingIcon,
  },
  {
    id: 'leaves',
    label: 'Leave Approvals',
    subtitle: 'Review, approve, or reject employee leave requests',
    Icon: CalendarIcon,
  },
  {
    id: 'salaries',
    label: 'Salaries',
    subtitle: 'Assign and revise employee compensation',
    Icon: WalletIcon,
  },
  {
    id: 'payroll',
    label: 'Payroll & Payslips',
    subtitle: 'Process monthly payroll and download PDF payslips',
    Icon: ReceiptIcon,
  },
]

const EMPLOYEE_NAV = [
  {
    id: 'dashboard',
    label: 'My Dashboard',
    subtitle: 'Your leave balances, recent requests, and compensation snapshot',
    Icon: DashboardIcon,
  },
  {
    id: 'my-leaves',
    label: 'My Leaves',
    subtitle: 'Add leave requests, view balances, and track approval status',
    Icon: CalendarIcon,
  },
  {
    id: 'my-compensation',
    label: 'Salary & Payslips',
    subtitle: 'View salary structure and download monthly payslips',
    Icon: ReceiptIcon,
  },
]

export default function App() {
  const [authUser, setAuthUser] = useState(null)
  const [authLoading, setAuthLoading] = useState(true)
  const [employees, setEmployees] = useState([])
  const [activePage, setActivePage] = useState('dashboard')
  const [sidebarOpen, setSidebarOpen] = useState(false)
  const [toasts, setToasts] = useState([])

  const notify = useCallback((message, type = 'success') => {
    const id = Date.now() + Math.random()
    setToasts((prev) => [...prev, { id, message, type }])
    setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id))
    }, 3500)
  }, [])

  const loadAuth = useCallback(async () => {
    try {
      const me = await lmsApi.getCurrentUser()
      setAuthUser(me)
      if (me?.authenticated && !me?.needsOrganization) {
        const list = await lmsApi.getEmployees().catch(() => [])
        setEmployees(list || [])
      }
    } catch {
      setAuthUser({ authenticated: false })
    } finally {
      setAuthLoading(false)
    }
  }, [])

  useEffect(() => {
    setUnauthorizedHandler(() => {
      setAuthUser({ authenticated: false })
      setEmployees([])
    })
    return () => setUnauthorizedHandler(null)
  }, [])

  useEffect(() => {
    let active = true
    lmsApi
      .getCurrentUser()
      .then(async (me) => {
        if (!active) return
        setAuthUser(me)
        if (me?.authenticated && !me?.needsOrganization) {
          const list = await lmsApi.getEmployees().catch(() => [])
          if (active) setEmployees(list || [])
        }
      })
      .catch(() => {
        if (active) setAuthUser({ authenticated: false })
      })
      .finally(() => {
        if (active) setAuthLoading(false)
      })
    return () => {
      active = false
    }
  }, [])

  const handleLogout = async () => {
    try {
      await lmsApi.logout()
    } catch {
      // Ignore logout network errors and reset UI
    }
    setAuthUser({ authenticated: false })
    setEmployees([])
    setActivePage('dashboard')
    setSidebarOpen(false)
  }

  if (authLoading) {
    return (
      <div className="login-page">
        <div className="login-card" style={{ textAlign: 'center' }}>
          Checking authentication…
        </div>
      </div>
    )
  }

  if (!authUser?.authenticated) {
    return (
      <>
        <LoginPage />
        <ToastContainer toasts={toasts} />
      </>
    )
  }

  if (authUser.needsOrganization) {
    return (
      <>
        <OrganizationSetupPage
          user={authUser}
          onCreated={loadAuth}
          onLogout={handleLogout}
          notify={notify}
        />
        <ToastContainer toasts={toasts} />
      </>
    )
  }

  const role = authUser.role || 'EMPLOYEE'
  const navItems = role === 'SUPER_ADMIN' ? SUPER_ADMIN_NAV : EMPLOYEE_NAV
  const currentNav = navItems.find((item) => item.id === activePage) || navItems[0]
  const currentEmployee =
    employees.find((emp) => String(emp.id) === String(authUser.employeeId)) ||
    employees.find((emp) => emp.email?.toLowerCase() === authUser.email?.toLowerCase()) ||
    null

  const navigate = (pageId) => {
    setActivePage(pageId)
    setSidebarOpen(false)
  }

  return (
    <div className="app-shell">
      <aside className={`sidebar ${sidebarOpen ? 'open' : ''}`}>
        <div className="brand">
          <div className="brand-mark">WP</div>
          <div>
            <div className="brand-title">WorkPulse LMS</div>
            <div className="brand-sub">{authUser.organizationName || 'Leave & Payroll'}</div>
          </div>
        </div>

        <div className="sidebar-user" style={{ flexDirection: 'row', alignItems: 'center', gap: 10 }}>
          {authUser.picture && (
            <img
              src={authUser.picture}
              alt=""
              width={32}
              height={32}
              style={{ borderRadius: '50%', objectFit: 'cover', flexShrink: 0 }}
            />
          )}
          <div style={{ minWidth: 0 }}>
            <div className="sidebar-user-name">{authUser.name}</div>
            <div className="sidebar-user-meta">{authUser.email}</div>
            <div className="sidebar-user-meta">Google OAuth2</div>
          </div>
        </div>

        <nav className="nav-list" aria-label="Main navigation">
          {navItems.map(({ id, label, Icon }) => (
            <button
              key={id}
              type="button"
              className={`nav-item ${activePage === id ? 'active' : ''}`}
              onClick={() => navigate(id)}
            >
              <Icon size={18} />
              <span>{label}</span>
            </button>
          ))}
        </nav>

        <div className="sidebar-footer">
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            style={{ width: '100%' }}
            onClick={handleLogout}
          >
            Sign Out
          </button>
        </div>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <div className="toolbar-group">
            <button
              type="button"
              className="btn btn-secondary btn-sm mobile-menu-btn"
              onClick={() => setSidebarOpen((o) => !o)}
              aria-label="Toggle navigation"
            >
              <MenuIcon size={18} />
            </button>
            <div>
              <h1 className="topbar-title">{currentNav.label}</h1>
              <p className="topbar-subtitle">{currentNav.subtitle}</p>
            </div>
          </div>
          <div className="toolbar-group">
            <span className={`badge ${role === 'SUPER_ADMIN' ? 'badge-info' : 'badge-success'}`}>
              {role === 'SUPER_ADMIN' ? 'Super Admin' : 'Employee'}
            </span>
            <button type="button" className="btn btn-secondary btn-sm" onClick={handleLogout}>
              Sign Out
            </button>
          </div>
        </header>

        <main className="page-content">
          {role === 'SUPER_ADMIN' ? (
            <>
              {activePage === 'dashboard' && (
                <DashboardPage onNavigate={navigate} notify={notify} />
              )}
              {activePage === 'employees' && (
                <EmployeesPage notify={notify} organizationId={authUser.organizationId} />
              )}
              {activePage === 'departments' && <DepartmentsPage notify={notify} />}
              {activePage === 'organizations' && <OrganizationsPage notify={notify} />}
              {activePage === 'leaves' && <LeavesPage notify={notify} />}
              {activePage === 'salaries' && <SalariesPage notify={notify} />}
              {activePage === 'payroll' && <PayrollPage notify={notify} />}
            </>
          ) : (
            <>
              {activePage === 'dashboard' && (
                <EmployeeDashboardPage
                  employee={currentEmployee}
                  onNavigate={navigate}
                  notify={notify}
                />
              )}
              {activePage === 'my-leaves' && (
                <EmployeeLeavesPage employee={currentEmployee} notify={notify} />
              )}
              {activePage === 'my-compensation' && (
                <EmployeeCompensationPage employee={currentEmployee} notify={notify} />
              )}
            </>
          )}
        </main>
      </div>

      <ToastContainer toasts={toasts} />
    </div>
  )
}
