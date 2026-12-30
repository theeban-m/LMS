import { useCallback, useEffect, useMemo, useState } from 'react'
import { lmsApi } from '../api/lmsApi'
import { PlusIcon } from '../components/Icons'
import Modal from '../components/Modal'
import StatusBadge from '../components/StatusBadge'
import { formatCurrency, formatDate } from '../utils/format'

const EMPTY_FORM = {
  employeeCode: '',
  firstName: '',
  lastName: '',
  email: '',
  phone: '',
  joiningDate: '',
  departmentId: '',
  designationId: '',
  salaryId: '',
  role: 'EMPLOYEE',
}

export default function EmployeesPage({ notify, organizationId }) {
  const [employees, setEmployees] = useState([])
  const [departments, setDepartments] = useState([])
  const [designations, setDesignations] = useState([])
  const [salaries, setSalaries] = useState([])
  const [statusFilter, setStatusFilter] = useState('')
  const [search, setSearch] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const [modalOpen, setModalOpen] = useState(false)
  const [editing, setEditing] = useState(null)
  const [form, setForm] = useState(EMPTY_FORM)
  const [submitting, setSubmitting] = useState(false)
  const [formError, setFormError] = useState('')

  const loadDropdownOptions = useCallback(async () => {
    const [deptRes, salRes] = await Promise.allSettled([
      lmsApi.getDepartments(),
      lmsApi.getSalaries(),
    ])
    if (deptRes.status === 'fulfilled') {
      setDepartments(deptRes.value || [])
    } else {
      notify(deptRes.reason?.message || 'Failed to load departments', 'error')
    }
    if (salRes.status === 'fulfilled') {
      setSalaries(salRes.value || [])
    } else {
      notify(salRes.reason?.message || 'Failed to load salary structures', 'error')
    }
  }, [notify])

  const loadEmployees = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const [empRes, deptRes, salRes] = await Promise.allSettled([
        lmsApi.getEmployees(statusFilter || undefined),
        lmsApi.getDepartments(),
        lmsApi.getSalaries(),
      ])
      if (empRes.status === 'fulfilled') {
        setEmployees(empRes.value || [])
      } else {
        setError(empRes.reason?.message || 'Failed to load employees')
      }
      if (deptRes.status === 'fulfilled') {
        setDepartments(deptRes.value || [])
      }
      if (salRes.status === 'fulfilled') {
        setSalaries(salRes.value || [])
      }
    } finally {
      setLoading(false)
    }
  }, [statusFilter])

  useEffect(() => {
    let active = true
    Promise.allSettled([
      lmsApi.getEmployees(statusFilter || undefined),
      lmsApi.getDepartments(),
      lmsApi.getSalaries(),
    ])
      .then(([empRes, deptRes, salRes]) => {
        if (!active) return
        if (empRes.status === 'fulfilled') {
          setEmployees(empRes.value || [])
          setError('')
        } else {
          setError(empRes.reason?.message || 'Failed to load employees')
        }
        if (deptRes.status === 'fulfilled') {
          setDepartments(deptRes.value || [])
        }
        if (salRes.status === 'fulfilled') {
          setSalaries(salRes.value || [])
        }
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [statusFilter])

  const loadDesignations = useCallback(
    async (deptId) => {
      if (!deptId) {
        setDesignations([])
        return
      }
      try {
        const list = await lmsApi.getDesignations(deptId)
        setDesignations(list || [])
      } catch (err) {
        setDesignations([])
        notify(err.message, 'error')
      }
    },
    [notify],
  )

  const openCreate = () => {
    setEditing(null)
    setForm(EMPTY_FORM)
    setDesignations([])
    setFormError('')
    setModalOpen(true)
    loadDropdownOptions()
  }

  const openEdit = (emp) => {
    setEditing(emp)
    setForm({
      employeeCode: emp.employeeCode || '',
      firstName: emp.firstName || '',
      lastName: emp.lastName || '',
      email: emp.email || '',
      phone: emp.phone || '',
      joiningDate: emp.joiningDate || '',
      departmentId: emp.departmentId ? String(emp.departmentId) : '',
      designationId: emp.designationId ? String(emp.designationId) : '',
      salaryId: emp.salaryId ? String(emp.salaryId) : '',
      role: emp.role || 'EMPLOYEE',
    })
    setFormError('')
    loadDropdownOptions()
    if (emp.departmentId) {
      loadDesignations(emp.departmentId)
    } else {
      setDesignations([])
    }
    setModalOpen(true)
  }

  const handleDepartmentChange = (deptId) => {
    setForm((prev) => ({ ...prev, departmentId: deptId, designationId: '' }))
    loadDesignations(deptId)
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setSubmitting(true)
    setFormError('')
    try {
      const payload = {
        firstName: form.firstName.trim(),
        lastName: form.lastName.trim(),
        email: form.email.trim(),
        phone: form.phone.trim() || null,
        joiningDate: form.joiningDate,
        departmentId: form.departmentId ? Number(form.departmentId) : null,
        designationId: form.designationId ? Number(form.designationId) : null,
        salaryId: form.salaryId ? Number(form.salaryId) : null,
        role: form.role || 'EMPLOYEE',
        ...(organizationId ? { organizationId: Number(organizationId) } : {}),
      }
      if (editing) {
        await lmsApi.updateEmployee(editing.id, payload)
        notify('Employee updated successfully')
      } else {
        await lmsApi.createEmployee({
          ...payload,
          employeeCode: form.employeeCode.trim(),
        })
        notify('Employee created successfully')
      }
      setModalOpen(false)
      loadEmployees()
    } catch (err) {
      setFormError(err.message)
    } finally {
      setSubmitting(false)
    }
  }

  const handleStatusChange = async (id, nextStatus) => {
    try {
      await lmsApi.updateEmployeeStatus(id, nextStatus)
      notify(`Status updated to ${nextStatus}`)
      loadEmployees()
    } catch (err) {
      notify(err.message, 'error')
    }
  }

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase()
    if (!q) return employees
    return employees.filter((e) =>
      [e.employeeCode, e.firstName, e.lastName, e.email, e.departmentName, e.designationTitle]
        .filter(Boolean)
        .some((v) => v.toLowerCase().includes(q)),
    )
  }, [employees, search])

  return (
    <>
      <div className="toolbar">
        <div className="toolbar-group">
          <input
            type="search"
            className="input"
            style={{ width: 260 }}
            placeholder="Search by name, code, email…"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
          <select
            className="select"
            style={{ width: 160 }}
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
          >
            <option value="">All Statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
            <option value="TERMINATED">Terminated</option>
          </select>
        </div>
        <button type="button" className="btn btn-primary" onClick={openCreate}>
          <PlusIcon size={16} />
          Add Employee
        </button>
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      <div className="card">
        <div className="card-header">
          <h2 className="card-title">Employees ({filtered.length})</h2>
        </div>
        {loading ? (
          <div className="empty-state">Loading employees…</div>
        ) : filtered.length === 0 ? (
          <div className="empty-state">No employees found.</div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Code</th>
                  <th>Employee</th>
                  <th>Department & Role</th>
                  <th>Salary</th>
                  <th>Access Role</th>
                  <th>Joining Date</th>
                  <th>Status</th>
                  <th className="text-right">Actions</th>
                </tr>
              </thead>
              <tbody>
                {filtered.map((emp) => (
                  <tr key={emp.id}>
                    <td className="mono">{emp.employeeCode}</td>
                    <td>
                      <div>
                        <strong>
                          {emp.firstName} {emp.lastName}
                        </strong>
                      </div>
                      <div className="text-muted">
                        {emp.email}
                        {emp.phone ? ` · ${emp.phone}` : ''}
                      </div>
                    </td>
                    <td>
                      <div>{emp.departmentName || '—'}</div>
                      <div className="text-muted">{emp.designationTitle || '—'}</div>
                    </td>
                    <td>
                      {emp.salaryId ? (
                        <>
                          <div>{emp.salaryName || `Salary #${emp.salaryId}`}</div>
                          <div className="text-muted">Net {formatCurrency(emp.netSalary)}</div>
                        </>
                      ) : (
                        '—'
                      )}
                    </td>
                    <td>
                      <StatusBadge
                        status={emp.role === 'SUPER_ADMIN' ? 'PROCESSED' : 'ACTIVE'}
                        label={emp.role === 'SUPER_ADMIN' ? 'Super Admin' : 'Employee'}
                      />
                    </td>
                    <td>{formatDate(emp.joiningDate)}</td>
                    <td>
                      <StatusBadge status={emp.status} />
                    </td>
                    <td className="text-right">
                      <div className="toolbar-group" style={{ justifyContent: 'flex-end' }}>
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          onClick={() => openEdit(emp)}
                        >
                          Edit
                        </button>
                        <select
                          className="select"
                          style={{ width: 120, padding: '4px 8px', fontSize: 12 }}
                          value={emp.status}
                          onChange={(e) => handleStatusChange(emp.id, e.target.value)}
                          aria-label={`Change status for ${emp.firstName} ${emp.lastName}`}
                        >
                          <option value="ACTIVE">ACTIVE</option>
                          <option value="INACTIVE">INACTIVE</option>
                          <option value="TERMINATED">TERMINATED</option>
                        </select>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {modalOpen && (
        <Modal
          title={editing ? `Edit ${editing.firstName} ${editing.lastName}` : 'Add New Employee'}
          onClose={() => setModalOpen(false)}
          footer={
            <>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => setModalOpen(false)}
              >
                Cancel
              </button>
              <button
                type="submit"
                form="employee-form"
                className="btn btn-primary"
                disabled={submitting}
              >
                {submitting ? 'Saving…' : editing ? 'Save Changes' : 'Create Employee'}
              </button>
            </>
          }
        >
          <form id="employee-form" className="form-grid" onSubmit={handleSubmit}>
            {formError && (
              <div className="alert alert-error form-field full">{formError}</div>
            )}
            {!editing && (
              <div className="form-field">
                <label className="form-label">Employee Code *</label>
                <input
                  className="input"
                  required
                  maxLength={50}
                  placeholder="EMP-001"
                  value={form.employeeCode}
                  onChange={(e) => setForm({ ...form, employeeCode: e.target.value })}
                />
              </div>
            )}
            <div className="form-field">
              <label className="form-label">Joining Date *</label>
              <input
                type="date"
                className="input"
                required
                value={form.joiningDate}
                onChange={(e) => setForm({ ...form, joiningDate: e.target.value })}
              />
            </div>
            <div className="form-field">
              <label className="form-label">First Name *</label>
              <input
                className="input"
                required
                maxLength={100}
                value={form.firstName}
                onChange={(e) => setForm({ ...form, firstName: e.target.value })}
              />
            </div>
            <div className="form-field">
              <label className="form-label">Last Name *</label>
              <input
                className="input"
                required
                maxLength={100}
                value={form.lastName}
                onChange={(e) => setForm({ ...form, lastName: e.target.value })}
              />
            </div>
            <div className="form-field">
              <label className="form-label">Email *</label>
              <input
                type="email"
                className="input"
                required
                maxLength={150}
                value={form.email}
                onChange={(e) => setForm({ ...form, email: e.target.value })}
              />
            </div>
            <div className="form-field">
              <label className="form-label">Phone</label>
              <input
                className="input"
                maxLength={20}
                value={form.phone}
                onChange={(e) => setForm({ ...form, phone: e.target.value })}
              />
            </div>
            <div className="form-field">
              <label className="form-label">Department</label>
              <select
                className="select"
                value={form.departmentId}
                onChange={(e) => handleDepartmentChange(e.target.value)}
              >
                <option value="">Select department</option>
                {departments.map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.name} ({d.code})
                  </option>
                ))}
              </select>
            </div>
            <div className="form-field">
              <label className="form-label">Designation</label>
              <select
                className="select"
                value={form.designationId}
                onChange={(e) => setForm({ ...form, designationId: e.target.value })}
                disabled={!form.departmentId}
              >
                <option value="">Select designation</option>
                {designations.map((des) => (
                  <option key={des.id} value={des.id}>
                    {des.title}
                  </option>
                ))}
              </select>
            </div>
            <div className="form-field">
              <label className="form-label">Salary</label>
              <select
                className="select"
                value={form.salaryId}
                onChange={(e) => setForm({ ...form, salaryId: e.target.value })}
              >
                <option value="">Select salary structure</option>
                {salaries
                  .filter((s) => s.isActive !== false || String(s.id) === form.salaryId)
                  .map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.name} — Net {formatCurrency(s.netSalary)}
                      {s.isActive === false ? ' (Inactive)' : ''}
                    </option>
                  ))}
              </select>
            </div>
            <div className="form-field">
              <label className="form-label">Role *</label>
              <select
                className="select"
                value={form.role}
                onChange={(e) => setForm({ ...form, role: e.target.value })}
              >
                <option value="EMPLOYEE">Employee</option>
                <option value="SUPER_ADMIN">Super Admin</option>
              </select>
            </div>
          </form>
        </Modal>
      )}
    </>
  )
}
