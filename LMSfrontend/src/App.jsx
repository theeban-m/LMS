import { useCallback, useEffect, useState } from 'react'
import { lmsApi } from './api/lmsApi'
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
import PayrollPage from './pages/PayrollPage'
import SalariesPage from './pages/SalariesPage'

const SESSION_KEY = 'workpulse_sample_session'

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
    subtitle: 'Manage employee profiles, departments, and status',
    Icon: UsersIcon,
  },
  {
    id: 'departments',
    label: 'Departments',
    subtitle: 'Organize departments and job designations',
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
    subtitle: 'Apply for leave and track approval status',
    Icon: CalendarIcon,
  },
  {
    id: 'my-compensation',
    label: 'Salary & Payslips',
    subtitle: 'View salary structure and download monthly payslips',
    Icon: ReceiptIcon,
  },
]

function loadSavedSession() {
  try {
    const raw = sessionStorage.getItem(SESSION_KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

export default function App() {
  const [session, setSession] = useState(loadSavedSession)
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

  const refreshEmployees = useCallback(() => {
    return lmsApi
      .getEmployees()
      .then((list) => {
        setEmployees(list || [])
        return list || []
      })
      .catch(() => [])
  }, [])

  useEffect(() => {
    let active = true
    lmsApi
      .getEmployees()
      .then((list) => {
        if (active) setEmployees(list || [])
      })
      .catch(() => {
        // Handled per-page when backend is unreachable
      })
    return () => {
      active = false
    }
  }, [session?.role, session?.employeeId])

  const handleLogin = (nextSession) => {
    sessionStorage.setItem(SESSION_KEY, JSON.stringify(nextSession))
    setSession(nextSession)
    setActivePage('dashboard')
    setSidebarOpen(false)
    refreshEmployees()
    notify(`Signed in as ${nextSession.userName} (${nextSession.provider})`)
  }

  const handleLogout = () => {
    sessionStorage.removeItem(SESSION_KEY)
    setSession(null)
    setActivePage('dashboard')
    setSidebarOpen(false)
    refreshEmployees()
  }

  if (!session) {
    return (
      <>
        <LoginPage employees={employees} onLogin={handleLogin} />
        <ToastContainer toasts={toasts} />
      </>
    )
  }

  const role = session.role
  const navItems = role === 'SUPER_ADMIN' ? SUPER_ADMIN_NAV : EMPLOYEE_NAV
  const currentNav = navItems.find((item) => item.id === activePage) || navItems[0]
  const currentEmployee =
    employees.find((emp) => String(emp.id) === String(session.employeeId)) ||
    employees[0] ||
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
            <div className="brand-sub">Leave & Payroll</div>
          </div>
        </div>

        <div className="sidebar-user">
          <div className="sidebar-user-name">{session.userName}</div>
          <div className="sidebar-user-meta">{session.email}</div>
          <div className="sidebar-user-meta">via {session.provider}</div>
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
              Switch Account
            </button>
          </div>
        </header>

        <main className="page-content">
          {role === 'SUPER_ADMIN' ? (
            <>
              {activePage === 'dashboard' && (
                <DashboardPage onNavigate={navigate} notify={notify} />
              )}
              {activePage === 'employees' && <EmployeesPage notify={notify} />}
              {activePage === 'departments' && <DepartmentsPage notify={notify} />}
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
