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
  cancel: (id) => unwrap(client.patch(`/appointments/${id}/cancel`)),
  reschedule: (id, slotId) => unwrap(client.patch(`/appointments/${id}/reschedule`, { slotId })),
  updateStatus: (id, status) => unwrap(client.patch(`/appointments/${id}/status`, { status })),
}

export const paymentApi = {
  createOrder: (appointmentId) => unwrap(client.post('/payments/create-order', { appointmentId })),
  verify: (payload) => unwrap(client.post('/payments/verify', payload)),
  payAtClinic: (appointmentId) => unwrap(client.post('/payments/pay-at-clinic', { appointmentId })),
  mine: (params) => unwrap(client.get('/payments/me', { params })),
  get: (id) => unwrap(client.get(`/payments/${id}`)),
}

export const reviewApi = {
  mineForAppointment: (appointmentId) => unwrap(client.get(`/appointments/${appointmentId}/review`)),
  createForAppointment: (appointmentId, payload) => unwrap(client.post(`/appointments/${appointmentId}/review`, payload)),
  doctorReviews: (doctorId, params) => unwrap(client.get(`/doctors/${doctorId}/reviews`, { params })),
}

export const doctorApi = {
  availability: () => unwrap(client.get('/doctors/me/availability')),
  saveAvailability: (availability) => unwrap(client.put('/doctors/me/availability', { availability })),
  breaks: () => unwrap(client.get('/doctors/me/breaks')),
  saveBreaks: (breaks) => unwrap(client.put('/doctors/me/breaks', { breaks })),
  holidays: () => unwrap(client.get('/doctors/me/holidays')),
  addHoliday: (payload) => unwrap(client.post('/doctors/me/holidays', payload)),
  appointments: (params) => unwrap(client.get('/appointments/doctor/me', { params })),
}

export const adminApi = {
  doctors: () => unwrap(client.get('/admin/doctors')),
  doctor: (id) => unwrap(client.get(`/admin/doctors/${id}`)),
  createDoctor: (payload) => unwrap(client.post('/admin/doctors', payload)),
  updateDoctor: (id, payload) => unwrap(client.put(`/admin/doctors/${id}`, payload)),
  updateDoctorStatus: (id, active) => unwrap(client.patch(`/admin/doctors/${id}/status`, { active })),
  createService: (payload) => unwrap(client.post('/admin/services', payload)),
  updateService: (id, payload) => unwrap(client.put(`/admin/services/${id}`, payload)),
  createLocation: (payload) => unwrap(client.post('/admin/locations', payload)),
  locations: () => unwrap(client.get('/admin/locations')),
  updateLocationStatus: (id, active) => unwrap(client.patch(`/admin/locations/${id}/status`, { active })),
  appointments: (params) => unwrap(client.get('/admin/appointments', { params })),
  payments: (params) => unwrap(client.get('/payments/admin', { params })),
  settlePayment: (id) => unwrap(client.patch(`/payments/admin/${id}/settle`)),
  refundPayment: (id) => unwrap(client.patch(`/payments/admin/${id}/refund`)),
}