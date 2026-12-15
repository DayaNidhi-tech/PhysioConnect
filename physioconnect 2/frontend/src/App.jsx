import { Navigate, Route, Routes } from 'react-router-dom'
import { AppLayout, PublicLayout } from './components/Layout'
import ProtectedRoute from './components/ProtectedRoute'
import RoleRoute from './components/RoleRoute'
import HomePage from './pages/HomePage'
import LoginPage from './pages/LoginPage'
import RegisterPage from './pages/RegisterPage'
import VerifyEmailPage from './pages/VerifyEmailPage'
import DoctorsPage from './pages/DoctorsPage'
import DoctorProfilePage from './pages/DoctorProfilePage'
import BookingPage from './pages/BookingPage'
import DashboardPage from './pages/DashboardPage'
import AppointmentsPage from './pages/AppointmentsPage'
import AppointmentDetailPage from './pages/AppointmentDetailPage'
import DoctorDashboardPage from './pages/DoctorDashboardPage'
import DoctorSchedulePage from './pages/DoctorSchedulePage'
import AdminDashboardPage from './pages/AdminDashboardPage'
import AdminDoctorsPage from './pages/AdminDoctorsPage'
import AdminServicesPage from './pages/AdminServicesPage'
import AdminLocationsPage from './pages/AdminLocationsPage'
import AdminAppointmentsPage from './pages/AdminAppointmentsPage'
import AdminPaymentsPage from './pages/AdminPaymentsPage'

export default function App() {
  return <Routes>
    <Route element={<PublicLayout />}>
      <Route path="/" element={<HomePage />} /><Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} /><Route path="/verify-email" element={<VerifyEmailPage />} />
      <Route path="/doctors" element={<DoctorsPage />} /><Route path="/doctors/:doctorId" element={<DoctorProfilePage />} />
    </Route>
    <Route element={<ProtectedRoute />}><Route element={<AppLayout />}>
      <Route element={<RoleRoute roles={['PATIENT']} />}>
        <Route path="/dashboard" element={<DashboardPage />} /><Route path="/book/:doctorId" element={<BookingPage />} />
        <Route path="/appointments" element={<AppointmentsPage />} /><Route path="/appointments/:appointmentId" element={<AppointmentDetailPage />} />
      </Route>
      <Route element={<RoleRoute roles={['DOCTOR']} />}>
        <Route path="/doctor" element={<DoctorDashboardPage />} /><Route path="/doctor/schedule" element={<DoctorSchedulePage />} />
      </Route>
      <Route element={<RoleRoute roles={['ADMIN']} />}>
        <Route path="/admin" element={<AdminDashboardPage />} /><Route path="/admin/doctors" element={<AdminDoctorsPage />} />
        <Route path="/admin/services" element={<AdminServicesPage />} /><Route path="/admin/locations" element={<AdminLocationsPage />} />
        <Route path="/admin/appointments" element={<AdminAppointmentsPage />} /><Route path="/admin/payments" element={<AdminPaymentsPage />} />
      </Route>
    </Route></Route>
    <Route path="*" element={<Navigate to="/" replace />} />
  </Routes>
}