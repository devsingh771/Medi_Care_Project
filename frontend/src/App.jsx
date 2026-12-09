import { Routes, Route, Navigate } from 'react-router-dom'
import { useSelector } from 'react-redux'
import Layout from './Layout.jsx'
import Dashboard from './pages/Dashboard.jsx'
import NewCase from './pages/NewCase.jsx'
import CaseDetail from './pages/CaseDetail.jsx'
import CarePlanView from './pages/CarePlanView.jsx'
import ReviewQueue from './pages/ReviewQueue.jsx'
import Users from './pages/Users.jsx'
import Login from './pages/Login.jsx'
import { PatientDashboard } from './pages/PatientDashboardView.jsx'

export default function App() {
  const { isAuthenticated, role, patientId } = useSelector((state) => state.auth);

  if (!isAuthenticated) {
    return (
      <Routes>
        <Route path="*" element={<Login />} />
      </Routes>
    )
  }

  if (role === 'doctor') {
    return (
      <Layout>
        <Routes>
          <Route path="/" element={<Dashboard />} />
          <Route path="/cases/new" element={<NewCase />} />
          <Route path="/cases/:id" element={<CaseDetail />} />
          <Route path="/cases/:id/plan" element={<CarePlanView />} />
          <Route path="/review" element={<ReviewQueue />} />
          <Route path="/users" element={<Users />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </Layout>
    )
  }

  // Else, role === 'patient'
  return (
    <Routes>
      <Route path="/" element={<Navigate to={`/patient/${patientId}`} replace />} />
      <Route path="/patient/:patientId" element={<PatientDashboard />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
