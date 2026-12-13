import client, { unwrap } from './client'

export const authApi = {
  register: (payload) => unwrap(client.post('/auth/register', payload)),
  login: (payload) => unwrap(client.post('/auth/login', payload)),
  verifyEmail: (token) => unwrap(client.get('/auth/verify-email', { params: { token } })),
  me: () => unwrap(client.get('/auth/me')),
  refresh: () => unwrap(client.post('/auth/refresh-token')),
  logout: () => unwrap(client.post('/auth/logout')),
}

export const catalogApi = {
  services: () => unwrap(client.get('/services')),
  locations: () => unwrap(client.get('/locations')),
  doctors: (params) => unwrap(client.get('/doctors', { params })),
  doctor: (doctorId) => unwrap(client.get(`/doctors/${doctorId}`)),
  slots: (doctorId, params) => unwrap(client.get(`/doctors/${doctorId}/slots`, { params })),
}

export const appointmentApi = {
  create: (payload) => unwrap(client.post('/appointments', payload)),
  mine: (params) => unwrap(client.get('/appointments/me', { params })),
  get: (id) => unwrap(client.get(`/appointments/${id}`)),
  history: (id) => unwrap(client.get(`/appointments/${id}/history`)),
  doctorMine: (params) => unwrap(client.get('/appointments/doctor/me', { params })),
  adminSearch: (params) => unwrap(client.get('/appointments/admin/search', { params })),
  adminCancel: (id, reason) => unwrap(client.patch(`/admin/appointments/${id}/cancel`, { reason })),
  updateStatus: (id, status) => unwrap(client.patch(`/appointments/${id}/status`, { status })),
  cancel: (id) => unwrap(client.patch(`/appointments/${id}/cancel`)),
}

export const paymentApi = {
  createOrder: (appointmentId) => unwrap(client.post('/payments/create-order', { appointmentId })),
  verify: (payload) => unwrap(client.post('/payments/verify', payload)),
  payAtClinic: (appointmentId) => unwrap(client.post('/payments/pay-at-clinic', { appointmentId })),
  mine: (params) => unwrap(client.get('/payments/me', { params })),
  doctorMine: (params) => unwrap(client.get('/payments/doctor/me', { params })),
  doctorEarnings: () => unwrap(client.get('/payments/doctor/me/earnings')),
  get: (id) => unwrap(client.get(`/payments/${id}`)),
  invoice: (id) => client.get(`/payments/${id}/invoice`, { responseType: 'blob' }),
  refund: (id, reason) => unwrap(client.post(`/payments/admin/${id}/refund`, { reason })),
  adminSearch: (params) => unwrap(client.get('/payments/admin/search', { params })),
  markPayAtClinicPaid: (id) => unwrap(client.patch(`/payments/admin/${id}/settle`)),
}

export const doctorApi = {
  patients: (params) => unwrap(client.get('/doctors/me/patients', { params })),
  patientHistory: (patientId, params) => unwrap(client.get(`/doctors/me/patients/${patientId}/appointments`, { params })),
  availability: () => unwrap(client.get('/doctors/me/availability')),
  saveAvailability: (availability) => unwrap(client.put('/doctors/me/availability', { availability })),
  breaks: () => unwrap(client.get('/doctors/me/breaks')),
  saveBreaks: (breaks) => unwrap(client.put('/doctors/me/breaks', { breaks })),
  holidays: () => unwrap(client.get('/doctors/me/holidays')),
  addHoliday: (payload) => unwrap(client.post('/doctors/me/holidays', payload)),
}

export const adminApi = {
  analytics: () => unwrap(client.get('/admin/analytics')),
  downloadAppointmentsReport: (params) => client.get('/admin/reports/appointments.csv', { params, responseType: 'blob' }),
  downloadPaymentsReport: (params) => client.get('/admin/reports/payments.csv', { params, responseType: 'blob' }),
  downloadAppointmentsPdf: (params) => client.get('/admin/reports/appointments.pdf', { params, responseType: 'blob' }),
  downloadPaymentsPdf: (params) => client.get('/admin/reports/payments.pdf', { params, responseType: 'blob' }),
  doctors: () => unwrap(client.get('/admin/doctors')),
  doctor: (id) => unwrap(client.get(`/admin/doctors/${id}`)),
  createDoctor: (payload) => unwrap(client.post('/admin/doctors', payload)),
  updateDoctor: (id, payload) => unwrap(client.put(`/admin/doctors/${id}`, payload)),
  updateDoctorStatus: (id, active) => unwrap(client.patch(`/admin/doctors/${id}/status`, { active })),
  createService: (payload) => unwrap(client.post('/admin/services', payload)),
  updateService: (id, payload) => unwrap(client.put(`/admin/services/${id}`, payload)),
  users: (params) => unwrap(client.get('/admin/users', { params })),
  activateUser: (id) => unwrap(client.patch(`/admin/users/${id}/activate`)),
  deactivateUser: (id) => unwrap(client.patch(`/admin/users/${id}/deactivate`)),
  locations: () => unwrap(client.get('/admin/locations')),
  createLocation: (payload) => unwrap(client.post('/admin/locations', payload)),
  updateLocation: (id, payload) => unwrap(client.put(`/admin/locations/${id}`, payload)),
  updateLocationStatus: (id, active) => unwrap(client.patch(`/admin/locations/${id}/status`, { active })),
}

export const patientApi = {
  profile: () => unwrap(client.get('/patients/me')),
  updateProfile: (payload) => unwrap(client.put('/patients/me', payload)),
}

export const reviewApi = {
  myReviews: (params) => unwrap(client.get('/doctors/me/reviews', { params })),
  create: (payload) => unwrap(client.post('/reviews', payload)),
  doctorReviews: (doctorId, params) => unwrap(client.get(`/doctors/${doctorId}/reviews`, { params })),
  adminReviews: (params) => unwrap(client.get('/admin/reviews', { params })),
  setVisibility: (id, visible) => unwrap(client.patch(`/admin/reviews/${id}/visibility`, { visible })),
}
