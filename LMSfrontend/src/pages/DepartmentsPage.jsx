import { useCallback, useEffect, useState } from 'react'
import { lmsApi } from '../api/lmsApi'
import { PlusIcon } from '../components/Icons'
import Modal from '../components/Modal'
import StatusBadge from '../components/StatusBadge'

export default function DepartmentsPage({ notify }) {
  const [departments, setDepartments] = useState([])
  const [selectedDept, setSelectedDept] = useState(null)
  const [designations, setDesignations] = useState([])
  const [loading, setLoading] = useState(true)
  const [loadingDesig, setLoadingDesig] = useState(false)

  const [deptModalOpen, setDeptModalOpen] = useState(false)
  const [editingDept, setEditingDept] = useState(null)
  const [deptForm, setDeptForm] = useState({ name: '', code: '', description: '' })
  const [deptError, setDeptError] = useState('')
  const [savingDept, setSavingDept] = useState(false)

  const [desigTitle, setDesigTitle] = useState('')
  const [savingDesig, setSavingDesig] = useState(false)
  const [editingDesig, setEditingDesig] = useState(null)
  const [editDesigTitle, setEditDesigTitle] = useState('')

  const refreshDepartments = useCallback(async () => {
    const list = await lmsApi.getDepartments()
    setDepartments(list || [])
    if (list && list.length > 0) {
      setSelectedDept((prev) => {
        if (!prev) return list[0]
        return list.find((d) => d.id === prev.id) || list[0]
      })
    } else {
      setSelectedDept(null)
    }
    return list
  }, [])

  useEffect(() => {
    let active = true
    lmsApi
      .getDepartments()
      .then((list) => {
        if (!active) return
        setDepartments(list || [])
        if (list && list.length > 0) {
          setSelectedDept((prev) => prev || list[0])
        }
      })
      .catch((err) => {
        if (active) notify(err.message, 'error')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [notify])

  const loadDesignations = useCallback(
    async (deptId) => {
      if (!deptId) {
        setDesignations([])
        return
      }
      setLoadingDesig(true)
      try {
        const list = await lmsApi.getDesignations(deptId)
        setDesignations(list || [])
      } catch (err) {
        notify(err.message, 'error')
      } finally {
        setLoadingDesig(false)
      }
    },
    [notify],
  )

  useEffect(() => {
    const deptId = selectedDept?.id
    if (!deptId) return
    let active = true
    lmsApi
      .getDesignations(deptId)
      .then((list) => {
        if (active) setDesignations(list || [])
      })
      .catch((err) => {
        if (active) notify(err.message, 'error')
      })
      .finally(() => {
        if (active) setLoadingDesig(false)
      })
    return () => {
      active = false
    }
  }, [selectedDept?.id, notify])

  const openCreateDept = () => {
    setEditingDept(null)
    setDeptForm({ name: '', code: '', description: '' })
    setDeptError('')
    setDeptModalOpen(true)
  }

  const openEditDept = (dept) => {
    setEditingDept(dept)
    setDeptForm({
      name: dept.name || '',
      code: dept.code || '',
      description: dept.description || '',
    })
    setDeptError('')
    setDeptModalOpen(true)
  }

  const handleSaveDept = async (e) => {
    e.preventDefault()
    setSavingDept(true)
    setDeptError('')
    try {
      const payload = {
        name: deptForm.name.trim(),
        code: deptForm.code.trim(),
        description: deptForm.description.trim() || null,
      }
      if (editingDept) {
        const updated = await lmsApi.updateDepartment(editingDept.id, payload)
        notify('Department updated successfully')
        setDeptModalOpen(false)
        await refreshDepartments()
        setSelectedDept(updated)
      } else {
        const created = await lmsApi.createDepartment(payload)
        notify('Department created successfully')
        setDeptModalOpen(false)
        setDeptForm({ name: '', code: '', description: '' })
        await refreshDepartments()
        setSelectedDept(created)
      }
    } catch (err) {
      setDeptError(err.message)
    } finally {
      setSavingDept(false)
    }
  }

  const handleDeleteDept = async (dept) => {
    if (!window.confirm(`Delete department "${dept.name}"?`)) return
    try {
      await lmsApi.deleteDepartment(dept.id)
      notify('Department deleted')
      await refreshDepartments()
    } catch (err) {
      notify(err.message, 'error')
    }
  }

  const handleAddDesignation = async (e) => {
    e.preventDefault()
    if (!selectedDept || !desigTitle.trim()) return
    setSavingDesig(true)
    try {
      await lmsApi.addDesignation(selectedDept.id, { title: desigTitle.trim() })
      notify('Designation added')
      setDesigTitle('')
      loadDesignations(selectedDept.id)
    } catch (err) {
      notify(err.message, 'error')
    } finally {
      setSavingDesig(false)
    }
  }

  const handleUpdateDesignation = async (e) => {
    e.preventDefault()
    if (!editingDesig || !editDesigTitle.trim()) return
    try {
      await lmsApi.updateDesignation(editingDesig.id, { title: editDesigTitle.trim() })
      notify('Designation updated')
      setEditingDesig(null)
      loadDesignations(selectedDept.id)
    } catch (err) {
      notify(err.message, 'error')
    }
  }

  const handleDeleteDesignation = async (des) => {
    if (!window.confirm(`Delete designation "${des.title}"?`)) return
    try {
      await lmsApi.deleteDesignation(des.id)
      notify('Designation deleted')
      loadDesignations(selectedDept.id)
    } catch (err) {
      notify(err.message, 'error')
    }
  }

  return (
    <>
      <div className="split-layout">
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Departments</h2>
            <button type="button" className="btn btn-primary btn-sm" onClick={openCreateDept}>
              <PlusIcon size={14} />
              New
            </button>
          </div>
          <div className="card-body" style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
            {loading ? (
              <div className="empty-state">Loading…</div>
            ) : departments.length === 0 ? (
              <div className="empty-state">No departments yet.</div>
            ) : (
              departments.map((dept) => (
                <button
                  key={dept.id}
                  type="button"
                  className={`list-item-btn ${selectedDept?.id === dept.id ? 'active' : ''}`}
                  onClick={() => setSelectedDept(dept)}
                >
                  <div>
                    <div style={{ fontWeight: 600 }}>{dept.name}</div>
                    <div className="text-muted mono">{dept.code}</div>
                  </div>
                  <StatusBadge status={dept.isActive !== false ? 'ACTIVE' : 'INACTIVE'} />
                </button>
              ))
            )}
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <div>
              <h2 className="card-title">
                {selectedDept ? `${selectedDept.name} (${selectedDept.code})` : 'Select a Department'}
              </h2>
              {selectedDept?.description && (
                <div className="text-muted" style={{ marginTop: 2 }}>
                  {selectedDept.description}
                </div>
              )}
            </div>
            {selectedDept && (
              <div className="toolbar-group">
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => openEditDept(selectedDept)}
                >
                  Edit
                </button>
                <button
                  type="button"
                  className="btn btn-danger btn-sm"
                  onClick={() => handleDeleteDept(selectedDept)}
                >
                  Delete
                </button>
              </div>
            )}
          </div>

          {!selectedDept ? (
            <div className="empty-state">Choose a department on the left to view designations.</div>
          ) : (
            <div className="card-body" style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
              <form
                onSubmit={handleAddDesignation}
                className="toolbar"
                style={{ background: 'var(--bg-subtle)', padding: 12, borderRadius: 8 }}
              >
                <input
                  className="input"
                  style={{ flex: 1, minWidth: 200 }}
                  placeholder="New designation title (e.g. Senior Engineer)"
                  maxLength={100}
                  required
                  value={desigTitle}
                  onChange={(e) => setDesigTitle(e.target.value)}
                />
                <button type="submit" className="btn btn-primary" disabled={savingDesig}>
                  <PlusIcon size={15} />
                  {savingDesig ? 'Adding…' : 'Add Designation'}
                </button>
              </form>

              {loadingDesig ? (
                <div className="empty-state">Loading designations…</div>
              ) : designations.length === 0 ? (
                <div className="empty-state">No designations in this department yet.</div>
              ) : (
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>ID</th>
                        <th>Designation Title</th>
                        <th>Status</th>
                        <th className="text-right">Actions</th>
                      </tr>
                    </thead>
                    <tbody>
                      {designations.map((des) => (
                        <tr key={des.id}>
                          <td className="mono">#{des.id}</td>
                          <td>
                            {editingDesig?.id === des.id ? (
                              <form
                                onSubmit={handleUpdateDesignation}
                                className="toolbar-group"
                              >
                                <input
                                  className="input"
                                  style={{ width: 200 }}
                                  required
                                  value={editDesigTitle}
                                  onChange={(e) => setEditDesigTitle(e.target.value)}
                                />
                                <button type="submit" className="btn btn-primary btn-sm">
                                  Save
                                </button>
                                <button
                                  type="button"
                                  className="btn btn-secondary btn-sm"
                                  onClick={() => setEditingDesig(null)}
                                >
                                  Cancel
                                </button>
                              </form>
                            ) : (
                              <strong>{des.title}</strong>
                            )}
                          </td>
                          <td>
                            <StatusBadge status={des.isActive !== false ? 'ACTIVE' : 'INACTIVE'} />
                          </td>
                          <td className="text-right">
                            <div className="toolbar-group" style={{ justifyContent: 'flex-end' }}>
                              <button
                                type="button"
                                className="btn btn-secondary btn-sm"
                                onClick={() => {
                                  setEditingDesig(des)
                                  setEditDesigTitle(des.title)
                                }}
                              >
                                Edit
                              </button>
                              <button
                                type="button"
                                className="btn btn-danger btn-sm"
                                onClick={() => handleDeleteDesignation(des)}
                              >
                                Delete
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
          )}
        </div>
      </div>

      {deptModalOpen && (
        <Modal
          title={editingDept ? `Edit ${editingDept.name}` : 'Create Department'}
          onClose={() => setDeptModalOpen(false)}
          footer={
            <>
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => setDeptModalOpen(false)}
              >
                Cancel
              </button>
              <button
                type="submit"
                form="dept-form"
                className="btn btn-primary"
                disabled={savingDept}
              >
                {savingDept ? 'Saving…' : editingDept ? 'Save Changes' : 'Create Department'}
              </button>
            </>
          }
        >
          <form id="dept-form" className="form-grid" onSubmit={handleSaveDept}>
            {deptError && <div className="alert alert-error form-field full">{deptError}</div>}
            <div className="form-field">
              <label className="form-label">Department Name *</label>
              <input
                className="input"
                required
                maxLength={100}
                placeholder="Engineering"
                value={deptForm.name}
                onChange={(e) => setDeptForm({ ...deptForm, name: e.target.value })}
              />
            </div>
            <div className="form-field">
              <label className="form-label">Code *</label>
              <input
                className="input"
                required
                maxLength={20}
                placeholder="ENG"
                value={deptForm.code}
                onChange={(e) => setDeptForm({ ...deptForm, code: e.target.value })}
              />
            </div>
            <div className="form-field full">
              <label className="form-label">Description</label>
              <textarea
                className="textarea"
                placeholder="Optional description…"
                value={deptForm.description}
                onChange={(e) => setDeptForm({ ...deptForm, description: e.target.value })}
              />
            </div>
          </form>
        </Modal>
      )}
    </>
  )
}
