import { useEffect, useState } from 'react'
import { Icon } from './Icons.jsx'
import {
  downloadReceiptHtml,
  formatDateTime,
  initials,
  isCredit,
  money,
  statusTone,
} from '../utils/format.js'

export function Avatar({ user, size = 'md' }) {
  const [imgFailed, setImgFailed] = useState(false)
  const photoUrl = user?.hasProfilePhoto
    ? `/api/auth/profile/photo?v=${user.profilePhotoVersion || user.id}`
    : null
  return (
    <span className={`avatar avatar-${size}`}>
      <span className="avatar-initials">{initials(user?.fullName || user?.name || '')}</span>
      {photoUrl && !imgFailed && (
        <img
          src={photoUrl}
          alt=""
          onError={() => setImgFailed(true)}
        />
      )}
    </span>
  )
}

export function StatusBadge({ status, label }) {
  const tone = statusTone(status)
  const text = label || String(status || 'UNKNOWN').replaceAll('_', ' ')
  return (
    <span className={`badge badge-${tone}`}>
      <span className="badge-dot" aria-hidden="true" />
      {text}
    </span>
  )
}

export function AnimatedAmount({ value, hidden = false, className = '' }) {
  const target = Number(value || 0)
  const [display, setDisplay] = useState(target)

  useEffect(() => {
    const prefersReduced = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
    if (prefersReduced || Math.abs(target - display) < 0.01) {
      setDisplay(target)
      return undefined
    }
    const startValue = display
    const startTime = performance.now()
    const duration = 420
    let frameId = 0
    const step = (now) => {
      const progress = Math.min(1, (now - startTime) / duration)
      const eased = 1 - (1 - progress) ** 3
      setDisplay(startValue + (target - startValue) * eased)
      if (progress < 1) {
        frameId = window.requestAnimationFrame(step)
      }
    }
    frameId = window.requestAnimationFrame(step)
    return () => window.cancelAnimationFrame(frameId)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [target])

  return (
    <span className={`tabular ${className}`.trim()}>
      {hidden ? '₹ ••••••' : money(display)}
    </span>
  )
}

export function Skeleton({ rows = 3, height = 18 }) {
  return (
    <div className="skeleton-stack" aria-busy="true" aria-label="Loading">
      {Array.from({ length: rows }, (_, i) => (
        <div
          key={i}
          className="skeleton-bar"
          style={{ height: `${height}px`, width: `${100 - (i % 3) * 14}%` }}
        />
      ))}
    </div>
  )
}

export function EmptyState({ icon, title, description, action }) {
  return (
    <div className="empty-state">
      <div className="empty-icon" aria-hidden="true">
        {icon || <Icon.Inbox size={22} />}
      </div>
      <h4>{title}</h4>
      {description && <p>{description}</p>}
      {action && <div className="empty-action">{action}</div>}
    </div>
  )
}

export function Field({ label, hint, error, children }) {
  return (
    <label className="field">
      <span className="field-label">{label}</span>
      {children}
      {hint && !error && <small className="field-hint">{hint}</small>}
      {error && <small className="field-error" role="alert">{error}</small>}
    </label>
  )
}

export function PageHeader({ eyebrow, title, description, actions }) {
  return (
    <div className="page-header">
      <div>
        {eyebrow && <span className="eyebrow">{eyebrow}</span>}
        <h2>{title}</h2>
        {description && <p className="page-desc">{description}</p>}
      </div>
      {actions && <div className="page-actions">{actions}</div>}
    </div>
  )
}

export function Modal({ title, eyebrow, onClose, children, size = 'md', labelledBy = 'modal-title' }) {
  useEffect(() => {
    const onKey = (event) => {
      if (event.key === 'Escape') onClose?.()
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])

  return (
    <div className="modal-backdrop" role="presentation" onClick={(e) => { if (e.target === e.currentTarget) onClose?.() }}>
      <section className={`modal modal-${size}`} role="dialog" aria-modal="true" aria-labelledby={labelledBy}>
        <div className="modal-head">
          <div>
            {eyebrow && <span className="eyebrow">{eyebrow}</span>}
            <h3 id={labelledBy}>{title}</h3>
          </div>
          {onClose && (
            <button type="button" className="icon-btn modal-close-btn" onClick={onClose} aria-label="Close">
              <Icon.X size={18} />
            </button>
          )}
        </div>
        <div className="modal-body">{children}</div>
      </section>
    </div>
  )
}

export function Toast({ toast, onDismiss }) {
  if (!toast) return null
  const message = typeof toast === 'string' ? toast : toast.message
  const tone = typeof toast === 'string' ? 'success' : (toast.tone || 'success')
  return (
    <div className={`toast toast-${tone}`} role="status" aria-live="polite">
      <span className="toast-icon" aria-hidden="true">
        {tone === 'error' ? <Icon.AlertTriangle size={16} /> : <Icon.Check size={16} />}
      </span>
      <span className="toast-text">{message}</span>
      {onDismiss && (
        <button type="button" className="toast-close" onClick={onDismiss} aria-label="Dismiss notification">
          <Icon.X size={14} />
        </button>
      )}
    </div>
  )
}

export function Pagination({ page, totalPages, totalElements, size, onPageChange }) {
  const safeTotal = Math.max(1, totalPages || 1)
  const start = totalElements === 0 ? 0 : page * size + 1
  const end = Math.min(totalElements, (page + 1) * size)
  return (
    <div className="pagination">
      <span className="pagination-meta">
        {totalElements === 0 ? 'No records' : `Showing ${start}–${end} of ${totalElements}`}
      </span>
      <div className="pagination-actions">
        <button
          type="button"
          className="btn btn-secondary btn-sm"
          disabled={page <= 0}
          onClick={() => onPageChange(page - 1)}
        >
          <Icon.ChevronLeft size={14} /> Previous
        </button>
        <span className="pagination-page">Page {page + 1} of {safeTotal}</span>
        <button
          type="button"
          className="btn btn-secondary btn-sm"
          disabled={page + 1 >= safeTotal}
          onClick={() => onPageChange(page + 1)}
        >
          Next <Icon.ChevronRight size={14} />
        </button>
      </div>
    </div>
  )
}

export function ReceiptModal({ receipt, onClose }) {
  if (!receipt) return null
  const credit = isCredit(receipt.transactionType)
  return (
    <Modal title="Transaction Receipt" eyebrow="SIMULATED LEDGER RECORD" onClose={onClose} size="md" labelledBy="receipt-modal-title">
      <div className="receipt-sheet">
        <div className="receipt-banner">
          <div>
            <span className="eyebrow">{receipt.transactionType}</span>
            <div className={`receipt-amount tabular ${credit ? 'text-success' : ''}`}>
              {credit ? '+' : '−'}{money(receipt.amount)}
            </div>
            <small className="text-muted">{formatDateTime(receipt.transactionDate)}</small>
          </div>
          <StatusBadge status={receipt.status || 'COMPLETED'} />
        </div>
        <dl className="detail-list">
          <div><dt>Reference ID</dt><dd className="mono">{receipt.transactionId}</dd></div>
          <div><dt>Account Holder</dt><dd>{receipt.accountHolderName || '—'}</dd></div>
          <div><dt>Account</dt><dd className="mono">{receipt.accountType} · {receipt.accountNumber}</dd></div>
          <div><dt>Balance After</dt><dd className="tabular">{money(receipt.balanceAfter)}</dd></div>
          <div><dt>Description</dt><dd>{receipt.description || '—'}</dd></div>
          <div><dt>Institution</dt><dd>{receipt.bankName || 'Thulasi Savings & Trust Bank'}</dd></div>
        </dl>
        <p className="sim-note">
          <Icon.Shield size={14} />
          <span>{receipt.simulationNotice || 'Simulated digital banking transaction generated by Thulasi Savings & Trust Bank.'}</span>
        </p>
      </div>
      <div className="modal-actions">
        <button type="button" className="btn btn-secondary" onClick={() => window.print()}>
          <Icon.Printer size={15} /> Print
        </button>
        <button type="button" className="btn btn-primary" onClick={() => downloadReceiptHtml(receipt)}>
          <Icon.Download size={15} /> Download receipt
        </button>
      </div>
    </Modal>
  )
}

export function ThemeToggle({ theme, onToggle, compact = false }) {
  const isDark = theme === 'dark'
  return (
    <button
      type="button"
      className={compact ? 'icon-btn' : 'btn btn-secondary btn-sm'}
      onClick={onToggle}
      aria-label={isDark ? 'Switch to light theme' : 'Switch to dark theme'}
      title={isDark ? 'Switch to light theme' : 'Switch to dark theme'}
    >
      {isDark ? <Icon.Sun size={16} /> : <Icon.Moon size={16} />}
      {!compact && <span>{isDark ? 'Light mode' : 'Dark mode'}</span>}
    </button>
  )
}

export function PasswordStrength({ password = '' }) {
  const checks = [
    { label: '8–64 characters', ok: password.length >= 8 && password.length <= 64 },
    { label: 'Uppercase letter', ok: /[A-Z]/.test(password) },
    { label: 'Lowercase letter', ok: /[a-z]/.test(password) },
    { label: 'Number', ok: /\d/.test(password) },
    { label: 'Symbol (no spaces)', ok: /[^A-Za-z\d\s]/.test(password) && !/\s/.test(password) },
  ]
  const score = checks.filter((c) => c.ok).length
  const tone = score <= 2 ? 'weak' : score <= 4 ? 'medium' : 'strong'
  return (
    <div className="pw-strength" aria-label={`Password strength: ${score} of 5 requirements met`}>
      <div className="pw-bars">
        {[1, 2, 3, 4, 5].map((i) => (
          <span key={i} className={`pw-bar${i <= score ? ` filled ${tone}` : ''}`} />
        ))}
      </div>
      <ul className="pw-list">
        {checks.map((item) => (
          <li key={item.label} className={item.ok ? 'met' : ''}>
            <Icon.Check size={12} /> {item.label}
          </li>
        ))}
      </ul>
    </div>
  )
}
