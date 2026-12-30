const API_BASE = '/api'

function csrfToken() {
  const cookie = document.cookie
    .split('; ')
    .find((entry) => entry.startsWith('XSRF-TOKEN='))

  return cookie ? decodeURIComponent(cookie.slice('XSRF-TOKEN='.length)) : ''
}

function buildQuery(paramsObj = {}) {
  const params = new URLSearchParams()
  Object.entries(paramsObj).forEach(([key, value]) => {
    if (value !== undefined && value !== null && String(value).trim() !== '') {
      params.set(key, String(value).trim())
    }
  })
  return params.size ? `?${params}` : ''
}

async function request(path, options = {}) {
  const method = options.method || 'GET'
  const headers = new Headers(options.headers || {})
  const token = csrfToken()

  if (token && !['GET', 'HEAD', 'OPTIONS', 'TRACE'].includes(method.toUpperCase())) {
    headers.set('X-XSRF-TOKEN', token)
  }

  if (options.body && !(options.body instanceof FormData)) {
    headers.set('Content-Type', 'application/json')
  }

  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    method,
    headers,
    credentials: 'include',
  })

  if (response.status === 204) return null

  const contentType = response.headers.get('content-type') || ''
  const payload = contentType.includes('application/json')
    ? await response.json()
    : await response.text()

  if (!response.ok) {
    const message = typeof payload === 'string'
      ? payload
      : payload.message || payload.error || 'The request could not be completed.'
    const error = new Error(message)
    error.status = response.status
    throw error
  }

  return payload
}

export const api = {
  // Public
  publicSettings: () => request('/settings/public'),
  csrf: () => request('/auth/csrf'),

  // Auth & Profile
  me: () => request('/auth/me'),
  register: (details) => request('/auth/register', {
    method: 'POST',
    body: JSON.stringify(details),
  }),
  login: (credentials) => request('/auth/login', {
    method: 'POST',
    body: JSON.stringify(credentials),
  }),
  forgotPassword: (email) => request('/auth/forgot-password', {
    method: 'POST',
    body: JSON.stringify({ email }),
  }),
  resetPassword: (details) => request('/auth/reset-password', {
    method: 'POST',
    body: JSON.stringify(details),
  }),
  changePassword: (details) => request('/auth/change-password', {
    method: 'POST',
    body: JSON.stringify(details),
  }),
  logout: () => request('/auth/logout', { method: 'POST' }),
  updateProfile: (details) => request('/auth/profile', {
    method: 'PATCH',
    body: JSON.stringify(details),
  }),
  uploadProfilePhoto: (file) => {
    const body = new FormData()
    body.append('file', file)
    return request('/auth/profile/photo', { method: 'PUT', body })
  },
  deleteProfilePhoto: () => request('/auth/profile/photo', { method: 'DELETE' }),

  // Customer Accounts & Requests
  accounts: () => request('/accounts'),
  accountRequests: () => request('/account-requests'),
  createAccountRequest: (details) => request('/account-requests', {
    method: 'POST',
    body: JSON.stringify(details),
  }),
  cancelAccountRequest: (id) => request(`/account-requests/${id}/cancel`, { method: 'POST' }),
  requestAccountStatus: (accountNumber, details) => request(
    `/account-requests/status/${encodeURIComponent(accountNumber)}`,
    { method: 'POST', body: JSON.stringify(details) },
  ),
  deposit: (details, idempotencyKey) => request('/accounts/deposit', {
    method: 'POST',
    headers: { 'Idempotency-Key': idempotencyKey },
    body: JSON.stringify(details),
  }),
  withdraw: (details, idempotencyKey) => request('/accounts/withdraw', {
    method: 'POST',
    headers: { 'Idempotency-Key': idempotencyKey },
    body: JSON.stringify(details),
  }),

  // Transactions & Transfers
  transactions: () => request('/transactions'),
  searchTransactions: (filters = {}) => request(`/transactions/search${buildQuery(filters)}`),
  exportTransactionsUrl: (filters = {}) => `${API_BASE}/transactions/export${buildQuery(filters)}`,
  transactionReceipt: (transactionId) => request(`/transactions/${encodeURIComponent(transactionId)}/receipt`),
  lookupRecipient: (accountNumber) => request(`/transactions/recipient-lookup${buildQuery({ accountNumber })}`),
  transfer: (details, idempotencyKey) => request('/transactions/transfer', {
    method: 'POST',
    headers: { 'Idempotency-Key': idempotencyKey },
    body: JSON.stringify(details),
  }),

  // Beneficiaries
  beneficiaries: () => request('/beneficiaries'),
  addBeneficiary: (details) => request('/beneficiaries', {
    method: 'POST',
    body: JSON.stringify(details),
  }),
  updateBeneficiary: (id, details) => request(`/beneficiaries/${id}`, {
    method: 'PUT',
    body: JSON.stringify(details),
  }),
  deleteBeneficiary: (id) => request(`/beneficiaries/${id}`, { method: 'DELETE' }),

  // Customer Notifications
  notifications: () => request('/notifications'),
  readNotification: (id) => request(`/notifications/${id}/read`, { method: 'POST' }),
  readAllNotifications: () => request('/notifications/read-all', { method: 'POST' }),
  deleteNotification: (id) => request(`/notifications/${id}`, { method: 'DELETE' }),

  // Admin
  adminOverview: () => request('/admin/overview'),
  adminUsers: (query = '', status = '') => request(`/admin/users${buildQuery({ query, status })}`),
  adminUser: (id) => request(`/admin/users/${id}`),
  adminUpdateCustomer: (id, details) => request(`/admin/users/${id}`, {
    method: 'PATCH',
    body: JSON.stringify(details),
  }),
  adminUpdateStatus: (id, status, reason = '') => request(`/admin/users/${id}/status`, {
    method: 'PATCH',
    body: JSON.stringify({ status, reason: reason || undefined }),
  }),
  adminOpenAccount: (id, details) => request(`/admin/users/${id}/accounts`, {
    method: 'POST',
    body: JSON.stringify(details),
  }),
  adminAccounts: (filters = {}) => request(`/admin/accounts${buildQuery(filters)}`),
  adminUpdateAccountLimits: (accountNumber, details) => request(
    `/admin/accounts/${encodeURIComponent(accountNumber)}/limits`,
    { method: 'PATCH', body: JSON.stringify(details) },
  ),
  adminAdjustBalance: (accountNumber, details) => request(
    `/admin/accounts/${encodeURIComponent(accountNumber)}/adjust`,
    { method: 'POST', body: JSON.stringify(details) },
  ),
  adminAccountRequests: () => request('/admin/account-requests'),
  adminApproveAccountRequest: (id, details) => request(`/admin/account-requests/${id}/approve`, {
    method: 'POST',
    body: JSON.stringify(details),
  }),
  adminRejectAccountRequest: (id, reason) => request(`/admin/account-requests/${id}/reject`, {
    method: 'POST',
    body: JSON.stringify({ reason }),
  }),
  adminSetAccountStatus: (accountNumber, requestedStatus, reason = '') => request(
    `/admin/accounts/${encodeURIComponent(accountNumber)}/status`,
    { method: 'PATCH', body: JSON.stringify({ requestedStatus, reason: reason || undefined }) },
  ),
  adminCloseAccount: (accountNumber) => request(
    `/admin/accounts/${encodeURIComponent(accountNumber)}`,
    { method: 'DELETE' },
  ),
  adminTransactions: (filters = {}) => request(`/admin/transactions${buildQuery(filters)}`),
  adminExportTransactionsUrl: (filters = {}) => `${API_BASE}/admin/transactions/export${buildQuery(filters)}`,
  adminSettings: () => request('/admin/settings'),
  adminUpdateSettings: (details) => request('/admin/settings', {
    method: 'PUT',
    body: JSON.stringify(details),
  }),
  adminLegacyAccounts: () => request('/admin/legacy-accounts'),
  adminLinkAccount: (id, accountNumber) => request(
    `/admin/users/${id}/accounts/${encodeURIComponent(accountNumber)}/link`,
    { method: 'POST' },
  ),
  adminSecurityEvents: () => request('/admin/security-events'),
  adminAuditLog: (query = '', action = '') => request(`/admin/audit-log${buildQuery({ query, action })}`),
  adminNotifications: () => request('/admin/notifications'),
  adminReadNotification: (id) => request(`/admin/notifications/${id}/read`, { method: 'POST' }),
  adminReadAllNotifications: () => request('/admin/notifications/read-all', { method: 'POST' }),
  adminDeleteNotification: (id) => request(`/admin/notifications/${id}`, { method: 'DELETE' }),
}
