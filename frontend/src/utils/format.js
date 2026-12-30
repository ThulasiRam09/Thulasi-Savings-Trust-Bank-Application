const moneyFormat = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
})

const compactMoneyFormat = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  notation: 'compact',
  maximumFractionDigits: 1,
})

const dateFormat = new Intl.DateTimeFormat('en-IN', {
  day: '2-digit',
  month: 'short',
  year: 'numeric',
})

const dateTimeFormat = new Intl.DateTimeFormat('en-IN', {
  day: '2-digit',
  month: 'short',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
})

export function money(value) {
  return moneyFormat.format(Number(value || 0))
}

export function compactMoney(value) {
  return compactMoneyFormat.format(Number(value || 0))
}

export function countFormat(value) {
  return new Intl.NumberFormat('en-IN').format(Number(value || 0))
}

export function formatDate(value) {
  if (!value) return '—'
  const parsed = new Date(value)
  return Number.isNaN(parsed.getTime()) ? value : dateFormat.format(parsed)
}

export function formatDateTime(value) {
  if (!value) return '—'
  const parsed = new Date(value)
  return Number.isNaN(parsed.getTime()) ? value : dateTimeFormat.format(parsed)
}

export function maskAccount(accountNumber = '') {
  const str = String(accountNumber || '')
  if (!str) return '—'
  return `•••• •••• ${str.slice(-4)}`
}

export function shortMask(accountNumber = '') {
  const str = String(accountNumber || '')
  if (!str) return '—'
  return `•••• ${str.slice(-4)}`
}

export function initials(name = '') {
  return name.trim().split(/\s+/).slice(0, 2).map((part) => part[0] || '').join('').toUpperCase() || 'TN'
}

export function isCredit(type = '') {
  return /deposit|transfer in|received|credit|opening|adjustment cr/i.test(String(type))
}

export function accountStatusLabel(status) {
  return status === 'DISABLED' ? 'INACTIVE' : (status || 'UNKNOWN')
}

export function statusTone(status = '') {
  const value = String(status).toUpperCase()
  if (['ACTIVE', 'APPROVED', 'COMPLETED', 'LOGIN_SUCCESS', 'PASSWORD_RESET_COMPLETED'].includes(value)) return 'success'
  if (['PENDING', 'FROZEN', 'INACTIVE', 'DISABLED', 'ACCOUNT_REQUEST', 'ACCOUNT_STATUS', 'WARNING'].includes(value)) return 'warning'
  if (['REJECTED', 'CLOSED', 'LOGIN_FAILED', 'LOGIN_BLOCKED', 'ERROR', 'CANCELLED'].includes(value)) return 'danger'
  return 'info'
}

export function greetingForNow() {
  const hour = new Date().getHours()
  if (hour < 12) return 'Good morning'
  if (hour < 17) return 'Good afternoon'
  return 'Good evening'
}

export function firstName(fullName = '') {
  return fullName.trim().split(/\s+/)[0] || 'Client'
}

export function makeIdempotencyKey() {
  return window.crypto?.randomUUID?.()
    || `${Date.now()}-${Math.random().toString(16).slice(2)}`
}

export function escapeHtml(str = '') {
  return String(str)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
}

export function downloadReceiptHtml(receipt) {
  const credit = isCredit(receipt.transactionType)
  const html = `<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8" />
<title>Receipt ${escapeHtml(receipt.transactionId)} - ${escapeHtml(receipt.bankName)}</title>
<style>
  body { font-family: Inter, -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif; background: #f4f6fb; color: #0f172a; margin: 0; padding: 40px 20px; }
  .sheet { max-width: 560px; margin: 0 auto; background: #fff; border: 1px solid #e2e8f0; border-radius: 16px; overflow: hidden; box-shadow: 0 20px 50px rgba(15,23,42,0.08); }
  .head { background: #0B1020; color: #f1f5f9; padding: 28px 32px; display: flex; justify-content: space-between; align-items: center; }
  .brand { font-size: 18px; font-weight: 700; letter-spacing: -0.02em; }
  .badge { background: rgba(45,212,191,0.16); color: #2DD4BF; border: 1px solid rgba(45,212,191,0.35); padding: 4px 10px; border-radius: 999px; font-size: 11px; font-weight: 700; letter-spacing: 0.06em; }
  .hero { padding: 28px 32px 20px; border-bottom: 1px solid #e2e8f0; }
  .label { color: #64748b; font-size: 11px; font-weight: 700; letter-spacing: 0.08em; text-transform: uppercase; }
  .amount { font-size: 36px; font-weight: 700; margin: 8px 0 4px; color: ${credit ? '#0d9488' : '#0f172a'}; font-variant-numeric: tabular-nums; }
  dl { margin: 0; padding: 8px 32px 24px; }
  .row { display: flex; justify-content: space-between; gap: 16px; padding: 13px 0; border-bottom: 1px solid #f1f5f9; font-size: 14px; }
  .row:last-child { border-bottom: 0; }
  dt { color: #64748b; }
  dd { margin: 0; font-weight: 600; text-align: right; word-break: break-word; }
  .notice { background: #f8fafc; border-top: 1px solid #e2e8f0; padding: 16px 32px; font-size: 12px; color: #64748b; line-height: 1.5; }
</style>
</head>
<body>
  <article class="sheet">
    <div class="head">
      <div class="brand">${escapeHtml(receipt.bankName || 'Thulasi Savings & Trust Bank')}</div>
      <div class="badge">${escapeHtml(receipt.status || 'COMPLETED')}</div>
    </div>
    <div class="hero">
      <div class="label">${escapeHtml(receipt.transactionType)}</div>
      <div class="amount">${credit ? '+' : '−'}${escapeHtml(money(receipt.amount))}</div>
      <div style="color:#64748b;font-size:13px;">${escapeHtml(formatDateTime(receipt.transactionDate))}</div>
    </div>
    <dl>
      <div class="row"><dt>Reference ID</dt><dd>${escapeHtml(receipt.transactionId)}</dd></div>
      <div class="row"><dt>Account Holder</dt><dd>${escapeHtml(receipt.accountHolderName || '—')}</dd></div>
      <div class="row"><dt>Account</dt><dd>${escapeHtml(receipt.accountType || '')} · ${escapeHtml(receipt.accountNumber)}</dd></div>
      <div class="row"><dt>Balance After</dt><dd>${escapeHtml(money(receipt.balanceAfter))}</dd></div>
      <div class="row"><dt>Description</dt><dd>${escapeHtml(receipt.description || '—')}</dd></div>
    </dl>
    <div class="notice">${escapeHtml(receipt.simulationNotice || 'Simulated digital banking transaction generated by Thulasi Savings & Trust Bank.')}</div>
  </article>
</body>
</html>`
  const blob = new Blob([html], { type: 'text/html;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `receipt-${receipt.transactionId}.html`
  document.body.appendChild(link)
  link.click()
  link.remove()
  window.setTimeout(() => URL.revokeObjectURL(url), 1000)
}
