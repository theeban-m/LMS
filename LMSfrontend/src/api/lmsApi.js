const API_BASE = '/api'
let unauthorizedHandler = null

export function setUnauthorizedHandler(fn) {
  unauthorizedHandler = fn
}

async function request(path, options = {}) {
  const { body, headers, ...rest } = options
  const response = await fetch(`${API_BASE}${path}`, {
    credentials: 'include',
    ...rest,
    headers: {
      ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
      ...headers,
    },
    body: body !== undefined ? JSON.stringify(body) : undefined,
  })

  if (response.status === 401 && unauthorizedHandler && path !== '/auth/me') {
    unauthorizedHandler()
  }

  let payload = null
  const contentType = response.headers.get('content-type') || ''
  if (contentType.includes('application/json')) {
    payload = await response.json()
  }

  if (!response.ok || (payload && payload.success === false)) {
    const validationMsg = payload?.validationErrors
      ? Object.entries(payload.validationErrors)
          .map(([field, msg]) => `${field}: ${msg}`)
          .join(' | ')
      : ''
    const message = validationMsg || payload?.message || `Request failed (${response.status})`
    const err = new Error(message)
    err.status = response.status
    err.validationErrors = payload?.validationErrors || null
    throw err
  }

  return payload?.data ?? payload
}

export const lmsApi = {
  // Auth & Organizations
  getCurrentUser: () => request('/auth/me'),
  logout: () => request('/auth/logout', { method: 'POST' }),
  getOrganizations: () => request('/organizations'),
  createOrganization: (data) => request('/organizations', { method: 'POST', body: data }),

  // Departments & Designations
  getDepartments: () => request('/departments'),
  createDepartment: (data) => request('/departments', { method: 'POST', body: data }),
  updateDepartment: (id, data) => request(`/departments/${id}`, { method: 'PUT', body: data }),
  deleteDepartment: (id) => request(`/departments/${id}`, { method: 'DELETE' }),
  getDesignations: (departmentId) => request(`/departments/${departmentId}/designations`),
  addDesignation: (departmentId, data) =>
    request(`/departments/${departmentId}/designations`, { method: 'POST', body: data }),
  updateDesignation: (id, data) =>
    request(`/departments/designations/${id}`, { method: 'PUT', body: data }),
  deleteDesignation: (id) => request(`/departments/designations/${id}`, { method: 'DELETE' }),

  // Employees
  getEmployees: (status) => {
    const query = status ? `?status=${encodeURIComponent(status)}` : ''
    return request(`/employees${query}`)
  },
  getEmployeeById: (id) => request(`/employees/${id}`),
  createEmployee: (data) => request('/employees', { method: 'POST', body: data }),
  updateEmployee: (id, data) => request(`/employees/${id}`, { method: 'PUT', body: data }),
  updateEmployeeStatus: (id, status) =>
    request(`/employees/${id}/status`, { method: 'PATCH', body: { status } }),

  // Leaves
  getLeaveTypes: () => request('/leaves/types'),
  createLeaveType: (data) => request('/leaves/types', { method: 'POST', body: data }),
  getLeaves: (status) => {
    const query = status ? `?status=${encodeURIComponent(status)}` : ''
    return request(`/leaves${query}`)
  },
  applyLeave: (data) => request('/leaves', { method: 'POST', body: data }),
  getEmployeeLeaves: (employeeId) => request(`/leaves/employee/${employeeId}`),
  getEmployeeBalances: (employeeId, year) => {
    const query = year ? `?year=${encodeURIComponent(year)}` : ''
    return request(`/leaves/employee/${employeeId}/balances${query}`)
  },
  approveLeave: (id) => request(`/leaves/${id}/approve`, { method: 'PUT' }),
  rejectLeave: (id, rejectionReason) =>
    request(`/leaves/${id}/reject`, { method: 'PUT', body: { rejectionReason } }),
  updateLeave: (id, data) => request(`/leaves/${id}`, { method: 'PUT', body: data }),
  deleteLeave: (id) => request(`/leaves/${id}`, { method: 'DELETE' }),

  // Salaries (Master)
  getSalaries: (activeOnly) => {
    const query = activeOnly ? '?activeOnly=true' : ''
    return request(`/salaries${query}`)
  },
  getSalaryById: (id) => request(`/salaries/${id}`),
  createSalary: (data) => request('/salaries', { method: 'POST', body: data }),
  updateSalary: (id, data) => request(`/salaries/${id}`, { method: 'PUT', body: data }),
  deleteSalary: (id) => request(`/salaries/${id}`, { method: 'DELETE' }),
  getActiveSalary: (employeeId) => request(`/salaries/employee/${employeeId}`),

  // Payroll
  getPayrollRuns: () => request('/payroll'),
  getPayrollRunById: (id) => request(`/payroll/${id}`),
  processPayroll: (data) => request('/payroll/process', { method: 'POST', body: data }),
  approvePayroll: (id, approvedBy) =>
    request(`/payroll/${id}/approve`, { method: 'PUT', body: { approvedBy } }),

  // Payslips
  getEmployeePayslips: (employeeId) => request(`/payslips/${employeeId}`),
  getPayslipById: (id) => request(`/payslips/detail/${id}`),
  downloadPayslipPdf: async (id, payslipNumber) => {
    const response = await fetch(`${API_BASE}/payslips/${id}/download`, {
      credentials: 'include',
    })
    if (!response.ok) {
      throw new Error(`Failed to download payslip (${response.status})`)
    }
    const blob = await response.blob()
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `payslip-${payslipNumber || id}.pdf`
    document.body.appendChild(link)
    link.click()
    link.remove()
    URL.revokeObjectURL(url)
  },
}
