import { useState, useEffect, useMemo } from 'react'
import { useDispatch } from 'react-redux'
import { logout } from '../redux/authSlice'
import { api } from '../api/client.js'
import {
  Box,
  Card,
  Typography,
  Button,
  Chip,
  TableContainer,
  Table,
  TableHead,
  TableBody,
  TableRow,
  TableCell,
  Paper,
  TextField,
  InputAdornment,
  FormControl,
  InputLabel,
  Select,
  MenuItem,
  IconButton,
  Dialog,
  DialogTitle,
  DialogContent,
  DialogActions,
  Alert,
  CircularProgress,
  Tooltip
} from '@mui/material'
import {
  Users as UsersIcon,
  UserPlus,
  Search,
  RefreshCw,
  Trash2,
  User
} from 'lucide-react'

const EMPTY_CREATE_FORM = {
  username: '',
  email: '',
  password: '',
  name: '',
  age: '',
  sex: 'Male',
}

export default function Users() {
  const dispatch = useDispatch()
  const [users, setUsers] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [authRequired, setAuthRequired] = useState(false)
  const [feedback, setFeedback] = useState(null)

  const [searchQuery, setSearchQuery] = useState('')

  // Create patient user dialog state
  const [createOpen, setCreateOpen] = useState(false)
  const [createForm, setCreateForm] = useState(EMPTY_CREATE_FORM)
  const [creating, setCreating] = useState(false)
  const [createError, setCreateError] = useState(null)

  // Delete dialog state
  const [deleteTarget, setDeleteTarget] = useState(null)
  const [deleting, setDeleting] = useState(false)

  const loadUsers = async () => {
    setLoading(true)
    setError(null)
    setAuthRequired(false)
    try {
      const list = await api.getUsers('patient')
      setUsers((list || []).filter((u) => u.role === 'patient'))
    } catch (err) {
      if (err.status === 401 || err.status === 403) {
        setAuthRequired(true)
        setError('Your session token is missing or expired. Please sign in again to view patient accounts.')
      } else {
        setError(err.message || 'Failed to load patient user accounts.')
      }
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadUsers()
  }, [])

  const filteredUsers = useMemo(() => {
    const q = searchQuery.trim().toLowerCase()
    return users.filter((u) => {
      if (u.role !== 'patient') return false
      if (!q) return true
      return (
        u.username?.toLowerCase().includes(q) ||
        u.email?.toLowerCase().includes(q) ||
        u.id?.toLowerCase().includes(q) ||
        u.patient_id?.toLowerCase().includes(q)
      )
    })
  }, [users, searchQuery])

  const openCreate = () => {
    setCreateForm(EMPTY_CREATE_FORM)
    setCreateError(null)
    setCreateOpen(true)
  }

  const handleCreateSubmit = async (e) => {
    e.preventDefault()
    setCreating(true)
    setCreateError(null)
    try {
      const payload = {
        username: createForm.username.trim(),
        email: createForm.email.trim(),
        password: createForm.password,
        role: 'patient',
        name: createForm.name.trim(),
        age: parseInt(createForm.age, 10) || 0,
        sex: createForm.sex,
      }
      const created = await api.register(payload)
      setCreateOpen(false)
      setFeedback(`Patient user "${created.username}" created (${created.id}).`)
      await loadUsers()
    } catch (err) {
      setCreateError(err.message || 'Failed to create patient user.')
    } finally {
      setCreating(false)
    }
  }

  const handleDeleteConfirm = async () => {
    if (!deleteTarget) return
    setDeleting(true)
    setError(null)
    try {
      await api.deleteUser(deleteTarget.id)
      const deletedName = deleteTarget.username
      setUsers((prev) => prev.filter((u) => u.id !== deleteTarget.id))
      setDeleteTarget(null)
      setFeedback(`Patient user "${deletedName}" deleted.`)
    } catch (err) {
      setError(err.message || 'Failed to delete patient user.')
      setDeleteTarget(null)
    } finally {
      setDeleting(false)
    }
  }

  return (
    <Box>
      {/* Topbar */}
      <Box sx={{
        bgcolor: 'background.paper',
        borderBottom: '1px solid #eee8e1',
        p: '18px 32px',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'space-between',
        position: 'sticky',
        top: 0,
        zIndex: 50
      }}>
        <Box>
          <Typography variant="h5" sx={{ fontWeight: 800, color: 'primary.dark', letterSpacing: '-0.02em', display: 'flex', alignItems: 'center', gap: 1 }}>
            <UsersIcon size={22} /> Patient Users
          </Typography>
          <Typography variant="body2" sx={{ color: 'text.secondary', mt: 0.2 }}>
            View and remove patient login accounts
          </Typography>
        </Box>
        <Button
          variant="contained"
          startIcon={<UserPlus size={16} />}
          onClick={openCreate}
          disabled={authRequired}
        >
          Add Patient User
        </Button>
      </Box>

      <Box sx={{ p: 4, maxWidth: 1440, mx: 'auto' }}>
        {feedback && (
          <Alert severity="success" onClose={() => setFeedback(null)} sx={{ mb: 3 }}>
            {feedback}
          </Alert>
        )}

        {error && (
          <Alert
            severity={authRequired ? 'warning' : 'error'}
            sx={{ mb: 3 }}
            action={
              authRequired ? (
                <Button color="inherit" size="small" sx={{ fontWeight: 700 }} onClick={() => dispatch(logout())}>
                  Sign In Again
                </Button>
              ) : null
            }
          >
            {error}
          </Alert>
        )}

        <Card>
          <Box sx={{
            p: 3,
            borderBottom: '1px dashed #eee8e1',
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            flexWrap: 'wrap',
            gap: 2
          }}>
            <Box>
              <Typography variant="h6" sx={{ fontWeight: 700, color: 'primary.dark' }}>
                Registered Patient Accounts
              </Typography>
              <Typography variant="body2" sx={{ color: 'text.secondary', mt: 0.2 }}>
                {filteredUsers.length} of {users.length} patient accounts shown
              </Typography>
            </Box>

            <Box sx={{ display: 'flex', alignItems: 'center', gap: 1.5, flexWrap: 'wrap' }}>
              <TextField
                size="small"
                placeholder="Search username, email, ID..."
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                InputProps={{
                  startAdornment: (
                    <InputAdornment position="start">
                      <Search size={16} style={{ color: '#9ca3af' }} />
                    </InputAdornment>
                  ),
                }}
                sx={{ minWidth: 260 }}
              />

              <IconButton onClick={loadUsers} sx={{ border: '1px solid #eee8e1', borderRadius: 2 }}>
                <RefreshCw size={16} />
              </IconButton>
            </Box>
          </Box>

          {loading ? (
            <Box sx={{ p: 6, display: 'flex', justifyContent: 'center' }}>
              <CircularProgress size={32} />
            </Box>
          ) : filteredUsers.length === 0 ? (
            <Box sx={{ p: 6, textAlign: 'center' }}>
              <Typography variant="h6" sx={{ fontWeight: 700, mb: 0.5 }}>No matching patient users</Typography>
              <Typography variant="body2" sx={{ color: 'text.secondary' }}>
                {users.length === 0 ? 'No patient user accounts available.' : 'Try adjusting your search query.'}
              </Typography>
            </Box>
          ) : (
            <TableContainer component={Paper} elevation={0} sx={{ borderRadius: 0 }}>
              <Table>
                <TableHead sx={{ bgcolor: '#fbfaf8' }}>
                  <TableRow>
                    <TableCell sx={{ fontWeight: 700, fontSize: '0.75rem', textTransform: 'uppercase', letterSpacing: '0.08em', color: 'text.secondary' }}>User ID</TableCell>
                    <TableCell sx={{ fontWeight: 700, fontSize: '0.75rem', textTransform: 'uppercase', letterSpacing: '0.08em', color: 'text.secondary' }}>Username</TableCell>
                    <TableCell sx={{ fontWeight: 700, fontSize: '0.75rem', textTransform: 'uppercase', letterSpacing: '0.08em', color: 'text.secondary' }}>Email</TableCell>
                    <TableCell sx={{ fontWeight: 700, fontSize: '0.75rem', textTransform: 'uppercase', letterSpacing: '0.08em', color: 'text.secondary' }}>Role</TableCell>
                    <TableCell sx={{ fontWeight: 700, fontSize: '0.75rem', textTransform: 'uppercase', letterSpacing: '0.08em', color: 'text.secondary' }}>Patient ID</TableCell>
                    <TableCell align="right" sx={{ fontWeight: 700, fontSize: '0.75rem', textTransform: 'uppercase', letterSpacing: '0.08em', color: 'text.secondary' }}>Actions</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {filteredUsers.map((u) => (
                    <TableRow key={u.id} hover sx={{ '&:last-child td': { borderBottom: 0 } }}>
                      <TableCell>
                        <Typography variant="body2" sx={{ fontFamily: 'Courier New, monospace', fontWeight: 700, color: 'primary.dark' }}>
                          {u.id}
                        </Typography>
                      </TableCell>
                      <TableCell>
                        <Typography variant="body2" sx={{ fontWeight: 700 }}>
                          {u.username}
                        </Typography>
                      </TableCell>
                      <TableCell>
                        <Typography variant="body2" sx={{ color: 'text.secondary' }}>
                          {u.email}
                        </Typography>
                      </TableCell>
                      <TableCell>
                        <Chip
                          size="small"
                          icon={<User size={14} />}
                          label="Patient"
                          color="info"
                          variant="outlined"
                          sx={{ fontWeight: 700, fontSize: '0.72rem' }}
                        />
                      </TableCell>
                      <TableCell>
                        {u.patient_id ? (
                          <Chip size="small" label={u.patient_id} variant="outlined" sx={{ fontFamily: 'Courier New, monospace', fontWeight: 600 }} />
                        ) : (
                          <Typography variant="body2" sx={{ color: 'text.disabled' }}>—</Typography>
                        )}
                      </TableCell>
                      <TableCell align="right">
                        <Tooltip title="Delete patient user">
                          <IconButton size="small" color="error" onClick={() => setDeleteTarget(u)}>
                            <Trash2 size={16} />
                          </IconButton>
                        </Tooltip>
                      </TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </TableContainer>
          )}
        </Card>
      </Box>

      {/* Create Patient User Dialog */}
      <Dialog open={createOpen} onClose={() => !creating && setCreateOpen(false)} fullWidth maxWidth="xs">
        <form onSubmit={handleCreateSubmit}>
          <DialogTitle sx={{ fontWeight: 800, color: 'primary.dark' }}>Add Patient User</DialogTitle>
          <DialogContent sx={{ display: 'flex', flexDirection: 'column', gap: 2, pt: '12px !important' }}>
            {createError && <Alert severity="error">{createError}</Alert>}
            <TextField
              label="Username"
              value={createForm.username}
              onChange={(e) => setCreateForm((f) => ({ ...f, username: e.target.value }))}
              required
              fullWidth
            />
            <TextField
              label="Email"
              type="email"
              value={createForm.email}
              onChange={(e) => setCreateForm((f) => ({ ...f, email: e.target.value }))}
              required
              fullWidth
            />
            <TextField
              label="Password"
              type="password"
              value={createForm.password}
              onChange={(e) => setCreateForm((f) => ({ ...f, password: e.target.value }))}
              required
              fullWidth
            />
            <TextField
              label="Patient Full Name"
              value={createForm.name}
              onChange={(e) => setCreateForm((f) => ({ ...f, name: e.target.value }))}
              required
              fullWidth
            />
            <Box sx={{ display: 'flex', gap: 1.5 }}>
              <TextField
                label="Age"
                type="number"
                value={createForm.age}
                onChange={(e) => setCreateForm((f) => ({ ...f, age: e.target.value }))}
                required
                fullWidth
              />
              <FormControl fullWidth>
                <InputLabel>Sex</InputLabel>
                <Select
                  value={createForm.sex}
                  label="Sex"
                  onChange={(e) => setCreateForm((f) => ({ ...f, sex: e.target.value }))}
                >
                  <MenuItem value="Male">Male</MenuItem>
                  <MenuItem value="Female">Female</MenuItem>
                  <MenuItem value="Other">Other</MenuItem>
                </Select>
              </FormControl>
            </Box>
          </DialogContent>
          <DialogActions sx={{ px: 3, pb: 2.5 }}>
            <Button onClick={() => setCreateOpen(false)} disabled={creating}>Cancel</Button>
            <Button type="submit" variant="contained" disabled={creating}>
              {creating ? <CircularProgress size={20} color="inherit" /> : 'Create Patient User'}
            </Button>
          </DialogActions>
        </form>
      </Dialog>

      {/* Delete Confirmation Dialog */}
      <Dialog open={!!deleteTarget} onClose={() => !deleting && setDeleteTarget(null)} fullWidth maxWidth="xs">
        <DialogTitle sx={{ fontWeight: 800, color: 'error.main' }}>Delete Patient User</DialogTitle>
        <DialogContent>
          <Typography variant="body2" sx={{ color: 'text.secondary', lineHeight: 1.6 }}>
            Are you sure you want to permanently delete patient user <strong>{deleteTarget?.username}</strong> ({deleteTarget?.id})? This action cannot be undone.
          </Typography>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2.5 }}>
          <Button onClick={() => setDeleteTarget(null)} disabled={deleting}>Cancel</Button>
          <Button variant="contained" color="error" onClick={handleDeleteConfirm} disabled={deleting}>
            {deleting ? <CircularProgress size={20} color="inherit" /> : 'Delete'}
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  )
}
