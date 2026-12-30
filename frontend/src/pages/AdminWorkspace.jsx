import { useEffect, useState } from 'react'
import { api } from '../api.js'
import { AdminActivityChart, VolumeDonutChart } from '../components/Charts.jsx'
import { BrandLogo, Icon } from '../components/Icons.jsx'
import { useSidebar } from '../utils/useSidebar.js'
import {
  Avatar,
  EmptyState,
  Field,
  Modal,
  PageHeader,
  Pagination,
  PasswordStrength,
  ReceiptModal,
  Skeleton,
  StatusBadge,
  ThemeToggle,
  Toast,
} from '../components/UI.jsx'
import {
  accountStatusLabel,
  countFormat,
  firstName,
  formatDate,
  formatDateTime,
  initials,
  isCredit,
  money,
  shortMask,
} from '../utils/format.js'

const ADMIN_NAV = [
  { key: 'Overview', label: 'Overview', icon: Icon.BarChart, section: 'Operations' },
  { key: 'Account Requests', label: 'Account Requests', icon: Icon.Inbox, section: 'Operations' },
  { key: 'Customers', label: 'Customers', icon: Icon.Users, section: 'Directory' },
  { key: 'Accounts', label: 'Accounts', icon: Icon.Wallet, section: 'Directory' },
  { key: 'Transactions', label: 'Transactions', icon: Icon.Activity, section: 'Directory' },
  { key: 'Bank Settings', label: 'Bank Settings', icon: Icon.Sliders, section: 'Governance' },
  { key: 'Notifications', label: 'Notifications', icon: Icon.Bell, section: 'Governance' },
  { key: 'Security Center', label: 'Security Center', icon: Icon.Shield, section: 'Governance' },
  { key: 'Audit Logs', label: 'Audit Logs', icon: Icon.List, section: 'Governance' },
  { key: 'Profile', label: 'Profile & Security', icon: Icon.User, section: 'Account' },
  { key: 'Settings', label: 'Settings', icon: Icon.Settings, section: 'Account' },
]

export default function AdminWorkspace({
  user,
  page,
  onNavigate,
  onLogout,
  busy,
  appError,
  onDismissError,
  toast,
  onDismissToast,
  theme,
  onToggleTheme,
  bankSettings,
  overview,
  users,
  userQuery,
  userStatus,
  selectedUser,
  legacyAccounts,
  requests,
  notifications,
  securityEvents,
  auditEntries,
  preferences,
  onPreferenceChange,
  onQueryChange,
  onStatusChange,
  onSearchUsers,
  onSelectUser,
  onUserStatus,
  onUpdateCustomer,
  onOpenAccount,
  onLinkAccount,
  onAccountStatus,
  onAccountClose,
  onReviewRequest,
  onReadNotification,
  onReadAllNotifications,
  onDeleteNotification,
  onRefreshOverview,
  onSettingsUpdated,
  onUpdateProfile,
  onUploadPhoto,
  onDeletePhoto,
  onChangePassword,
  onNotify,
}) {
  const { collapsed, width, dragging, mobileOpen, setMobileOpen, toggleDesktop, startResize } = useSidebar()
  const [notifOpen, setNotifOpen] = useState(false)
  const [globalSearch, setGlobalSearch] = useState('')
  const [receipt, setReceipt] = useState(null)
  const [openAccountModal, setOpenAccountModal] = useState(false)

  const bankName = bankSettings?.bankName || 'Thulasi Savings & Trust Bank'
  const sections = ['Operations', 'Directory', 'Governance', 'Account']

  const nav = (nextPage) => {
    setMobileOpen(false)
    setNotifOpen(false)
    onNavigate(nextPage)
  }

  const handleGlobalSearch = async (event) => {
    event.preventDefault()
    const q = globalSearch.trim()
    if (!q) return
    await onSearchUsers(q, '')
    nav('Customers')
  }

  const openReceipt = async (txnId) => {
    try {
      setReceipt(await api.transactionReceipt(txnId))
    } catch (err) {
      onNotify(err.message || 'Could not load receipt.', 'error')
    }
  }

  return (
    <div
      className={`app-shell${collapsed ? ' sidebar-collapsed' : ''}${dragging ? ' sidebar-dragging' : ''}`}
      style={{ '--sidebar-w': `${width}px` }}
    >
      <button
        type="button"
        className={`sidebar-scrim${mobileOpen ? ' open' : ''}`}
        aria-label="Close navigation"
        onClick={() => setMobileOpen(false)}
      />

      <aside className={`sidebar${mobileOpen ? ' open' : ''}`}>
        <button
          type="button"
          className="sidebar-brand"
          onClick={() => nav('Overview')}
          aria-label={`${bankName} admin console`}
        >
          <BrandLogo compact={collapsed} name={bankName} subtitle="Admin Console" />
        </button>

        <nav className="sidebar-nav" aria-label="Admin navigation">
          {sections.map((section) => (
            <div key={section} className="nav-group">
              <div className="nav-section-label">{section}</div>
              {ADMIN_NAV.filter((item) => item.section === section).map((item) => {
                const IconComp = item.icon
                const active = page === item.key
                return (
                  <button
                    key={item.key}
                    type="button"
                    className={`nav-item${active ? ' active' : ''}`}
                    aria-current={active ? 'page' : undefined}
                    onClick={() => nav(item.key)}
                    title={collapsed ? item.label : undefined}
                  >
                    <IconComp size={17} />
                    <span className="nav-label">{item.label}</span>
                    {item.key === 'Account Requests' && Number(overview?.pendingAccountRequests) > 0 && (
                      <span className="nav-badge">{overview.pendingAccountRequests}</span>
                    )}
                    {item.key === 'Notifications' && notifications.unreadCount > 0 && (
                      <span className="nav-badge">{notifications.unreadCount > 99 ? '99+' : notifications.unreadCount}</span>
                    )}
                  </button>
                )
              })}
            </div>
          ))}
        </nav>

        <div className="sidebar-footer">
          <button type="button" className="sidebar-user-btn" onClick={() => nav('Profile')}>
            <Avatar user={user} size="sm" />
            <span className="sidebar-user-meta">
              <b>{user.fullName}</b>
              <small>Administrator</small>
            </span>
          </button>
          <button type="button" className="nav-item" onClick={onLogout} disabled={busy} title={collapsed ? 'Sign out' : undefined}>
            <Icon.LogOut size={17} />
            <span className="nav-label">Sign out</span>
          </button>
        </div>

        <div
          className="sidebar-resize-handle"
          role="separator"
          aria-orientation="vertical"
          aria-label="Drag to resize or collapse sidebar"
          title="Drag left or right to resize sidebar"
          onPointerDown={startResize}
          onDoubleClick={toggleDesktop}
        />
      </aside>

      <div className="shell-main">
        <header className="topbar">
          <div className="topbar-left">
            <button type="button" className="icon-btn menu-toggle" aria-label="Open navigation" onClick={() => setMobileOpen(true)}>
              <Icon.Menu size={18} />
            </button>
            <button
              type="button"
              className="icon-btn desktop-sidebar-toggle"
              aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
              title={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
              onClick={toggleDesktop}
            >
              {collapsed ? <Icon.PanelLeftOpen size={17} /> : <Icon.PanelLeftClose size={17} />}
            </button>
            <form className="topbar-search" role="search" onSubmit={handleGlobalSearch}>
              <Icon.Search size={15} />
              <input
                aria-label="Quick search customers or accounts"
                placeholder="Search customers, accounts, or emails…"
                value={globalSearch}
                onChange={(e) => setGlobalSearch(e.target.value)}
              />
            </form>
          </div>

          <div className="topbar-right">
            <ThemeToggle theme={theme} onToggle={onToggleTheme} compact />
            <div className="notif-wrap">
              <button
                type="button"
                className="icon-btn"
                aria-label="Open admin notifications"
                aria-expanded={notifOpen}
                onClick={() => setNotifOpen((v) => !v)}
              >
                <Icon.Bell size={18} />
                {notifications.unreadCount > 0 && (
                  <span className="notif-count">{notifications.unreadCount > 99 ? '99+' : notifications.unreadCount}</span>
                )}
              </button>
              {notifOpen && (
                <div className="notif-popover" role="dialog" aria-label="Admin notifications">
                  <div className="notif-head">
                    <strong>Operational Alerts</strong>
                    <button type="button" className="link-btn" onClick={onReadAllNotifications}>Mark all read</button>
                  </div>
                  <div className="notif-list">
                    {notifications.items?.length ? notifications.items.slice(0, 8).map((item) => (
                      <div key={item.id} className={`notif-row${item.read ? '' : ' unread'}`}>
                        <button type="button" className="notif-row-main" onClick={() => { onReadNotification(item); setNotifOpen(false) }}>
                          <b>{item.title}</b>
                          <p>{item.message}</p>
                          <small>{formatDateTime(item.createdAt)}</small>
                        </button>
                        <button type="button" className="icon-btn" aria-label="Delete notification" onClick={() => onDeleteNotification(item.id)}>
                          <Icon.X size={14} />
                        </button>
                      </div>
                    )) : (
                      <EmptyState title="No alerts" description="Operational notifications will appear here." />
                    )}
                  </div>
                </div>
              )}
            </div>
            <button type="button" className="btn btn-primary btn-sm" onClick={() => setOpenAccountModal(true)}>
              <Icon.Plus size={14} /> Open Account
            </button>
          </div>
        </header>

        <main className="shell-content">
          {appError && (
            <div className="alert alert-error" role="alert">
              <span>{appError}</span>
              <button type="button" className="btn btn-ghost btn-sm" onClick={onDismissError}>Dismiss</button>
            </div>
          )}

          {page === 'Overview' && (
            <AdminOverviewView
              overview={overview}
              requests={requests}
              onNavigate={nav}
              onSelectCustomer={async (id) => { nav('Customers'); await onSelectUser(id) }}
              onOpenReceipt={openReceipt}
              onRefresh={onRefreshOverview}
              busy={busy}
            />
          )}

          {page === 'Account Requests' && (
            <AdminRequestsView requests={requests} bankSettings={bankSettings} busy={busy} onReview={onReviewRequest} />
          )}

          {page === 'Customers' && (
            <AdminCustomersView
              users={users}
              query={userQuery}
              status={userStatus}
              selected={selectedUser}
              legacyAccounts={legacyAccounts}
              bankSettings={bankSettings}
              busy={busy}
              onQueryChange={onQueryChange}
              onStatusChange={onStatusChange}
              onSearch={onSearchUsers}
              onSelect={onSelectUser}
              onUserStatus={onUserStatus}
              onUpdateCustomer={onUpdateCustomer}
              onOpenAccount={onOpenAccount}
              onLinkAccount={onLinkAccount}
              onAccountStatus={onAccountStatus}
              onAccountClose={onAccountClose}
              onOpenReceipt={openReceipt}
            />
          )}

          {page === 'Accounts' && (
            <AdminAccountsView
              overview={overview}
              onNotify={onNotify}
              onRefreshOverview={onRefreshOverview}
            />
          )}

          {page === 'Transactions' && (
            <AdminTransactionsView onOpenReceipt={openReceipt} />
          )}

          {page === 'Bank Settings' && (
            <AdminSettingsView onSettingsUpdated={onSettingsUpdated} onNotify={onNotify} />
          )}

          {page === 'Notifications' && (
            <AdminNotificationsView
              notifications={notifications}
              onRead={onReadNotification}
              onReadAll={onReadAllNotifications}
              onDelete={onDeleteNotification}
            />
          )}

          {page === 'Security Center' && (
            <AdminSecurityView overview={overview} events={securityEvents} />
          )}

          {page === 'Audit Logs' && (
            <AdminAuditView initialEntries={auditEntries} />
          )}

          {page === 'Profile' && (
            <AdminProfileView
              user={user}
              busy={busy}
              onUpdateProfile={onUpdateProfile}
              onUploadPhoto={onUploadPhoto}
              onDeletePhoto={onDeletePhoto}
              onChangePassword={onChangePassword}
            />
          )}

          {page === 'Settings' && (
            <div className="form-stack animate-in">
              <PageHeader eyebrow="Preferences" title="Settings" description="Admin browser preferences and theme." />
              <section className="panel">
                <div className="setting-row">
                  <span><b>Color theme</b><small>Saved locally in your browser.</small></span>
                  <ThemeToggle theme={theme} onToggle={onToggleTheme} />
                </div>
                <label className="setting-row">
                  <span><b>Alert polling</b><small>Automatically refresh operational notifications every 20 seconds.</small></span>
                  <input type="checkbox" checked={preferences.transactionAlerts !== false} onChange={(e) => onPreferenceChange('transactionAlerts', e.target.checked)} />
                </label>
              </section>
            </div>
          )}
        </main>

        <footer className="shell-footer">
          <span>{bankName} · Administrator Console</span>
          <span>Role-isolated · Audited actions · Append-only ledger</span>
        </footer>
      </div>

      {openAccountModal && (
        <QuickOpenAccountModal
          users={users}
          bankSettings={bankSettings}
          busy={busy}
          onClose={() => setOpenAccountModal(false)}
          onSearch={onSearchUsers}
          onOpen={async (id, details) => {
            await onOpenAccount(id, details)
            setOpenAccountModal(false)
          }}
        />
      )}

      <ReceiptModal receipt={receipt} onClose={() => setReceipt(null)} />
      <Toast toast={toast} onDismiss={onDismissToast} />
    </div>
  )
}

function AdminOverviewView({ overview, requests, onNavigate, onSelectCustomer, onOpenReceipt, onRefresh, busy }) {
  const [range, setRange] = useState(30)
  if (!overview) {
    return (
      <section className="panel">
        <Skeleton rows={6} height={24} />
      </section>
    )
  }

  const cutoff = new Date()
  cutoff.setDate(cutoff.getDate() - range)
  const dailySeries = (overview.dailyActivity || []).filter((d) => new Date(`${d.date}T12:00:00`) >= cutoff)
  const pending = requests.filter((r) => r.status === 'PENDING').slice(0, 5)
  const recentAudit = overview.recentAuditEvents || []
  const recentTxns = overview.recentTransactions || overview.recentFinancialTransactions || []

  return (
    <div className="form-stack animate-in">
      <PageHeader
        eyebrow="Bank Operations"
        title="Administration Overview"
        description="Live database-backed metrics across customers, accounts, ledger volume, and governance."
        actions={(
          <>
            <button type="button" className="btn btn-secondary btn-sm" onClick={onRefresh} disabled={busy}>
              <Icon.Refresh size={14} /> Refresh
            </button>
            <button type="button" className="btn btn-primary btn-sm" onClick={() => onNavigate('Bank Settings')}>
              <Icon.Sliders size={14} /> Bank Settings
            </button>
          </>
        )}
      />

      <section className="grid-4">
        <article className="stat-card">
          <div className="stat-top"><span className="stat-label">Total Customers</span><span className="stat-icon primary"><Icon.Users size={16} /></span></div>
          <strong className="stat-value tabular">{countFormat(overview.totalRegisteredUsers)}</strong>
          <small className="stat-note">{countFormat(overview.activeUsers)} active · {countFormat(overview.inactiveUsers)} pending/disabled</small>
        </article>
        <article className="stat-card">
          <div className="stat-top"><span className="stat-label">Active Accounts</span><span className="stat-icon success"><Icon.Wallet size={16} /></span></div>
          <strong className="stat-value tabular">{countFormat(overview.activeAccounts)}</strong>
          <small className="stat-note">{countFormat(overview.frozenAccounts)} frozen · {countFormat(overview.closedAccounts)} closed</small>
        </article>
        <button type="button" className="stat-card" onClick={() => onNavigate('Account Requests')}>
          <div className="stat-top"><span className="stat-label">Pending Requests</span><span className="stat-icon warning"><Icon.Inbox size={16} /></span></div>
          <strong className="stat-value tabular">{countFormat(overview.pendingAccountRequests)}</strong>
          <small className="stat-note">Click to review queue</small>
        </button>
        <article className="stat-card">
          <div className="stat-top"><span className="stat-label">Transactions Today</span><span className="stat-icon secondary"><Icon.Activity size={16} /></span></div>
          <strong className="stat-value tabular">{countFormat(overview.transactionsToday)}</strong>
          <small className="stat-note">Total balance {money(overview.totalBankBalance)}</small>
        </article>
      </section>

      <section className="grid-3">
        <article className="stat-card">
          <span className="stat-label">Total Deposits</span>
          <strong className="stat-value tabular text-success">{money(overview.totalDeposits)}</strong>
          <small className="stat-note">Today: {money(overview.depositsToday)}</small>
        </article>
        <article className="stat-card">
          <span className="stat-label">Total Withdrawals</span>
          <strong className="stat-value tabular">{money(overview.totalWithdrawals)}</strong>
          <small className="stat-note">Today: {money(overview.withdrawalsToday)}</small>
        </article>
        <article className="stat-card">
          <span className="stat-label">Transfer Volume</span>
          <strong className="stat-value tabular">{money(overview.totalTransferVolume || 0)}</strong>
          <small className="stat-note">Today: {money(overview.transfersToday || 0)}</small>
        </article>
      </section>

      <section className="grid-dashboard">
        <article className="panel">
          <div className="panel-head">
            <div>
              <span className="eyebrow">Ledger Trend</span>
              <h3>Daily Transaction Activity</h3>
              <p>Aggregated deposits, withdrawals, and outgoing transfers</p>
            </div>
            <select style={{ width: 'auto' }} aria-label="Activity date range" value={range} onChange={(e) => setRange(Number(e.target.value))}>
              <option value={7}>Last 7 days</option>
              <option value={30}>Last 30 days</option>
              <option value={90}>Last 90 days</option>
            </select>
          </div>
          {dailySeries.length ? (
            <AdminActivityChart data={dailySeries} />
          ) : (
            <EmptyState icon={<Icon.BarChart size={22} />} title="No activity in range" description="Daily series will populate as transactions post." />
          )}
        </article>

        <article className="panel">
          <div className="panel-head">
            <div>
              <span className="eyebrow">Volume Mix</span>
              <h3>Transaction Breakdown</h3>
              <p>Lifetime ledger distribution</p>
            </div>
          </div>
          <VolumeDonutChart
            deposits={overview.totalDeposits}
            withdrawals={overview.totalWithdrawals}
            transfers={overview.totalTransferVolume || 0}
          />
        </article>
      </section>

      <section className="grid-2">
        <article className="panel">
          <div className="panel-head">
            <div><span className="eyebrow">Review Queue</span><h3>Pending Account Requests</h3></div>
            <button type="button" className="link-btn" onClick={() => onNavigate('Account Requests')}>View all</button>
          </div>
          {pending.length ? (
            <div className="txn-list">
              {pending.map((req) => (
                <div className="txn-row" key={req.id}>
                  <div>
                    <b>#{req.id} · {req.customerName}</b>
                    <small>{req.requestType === 'OPEN_ACCOUNT' ? `Open ${req.accountType}` : `Status ${req.requestedStatus}`} · {formatDate(req.createdAt)}</small>
                  </div>
                  <button type="button" className="btn btn-secondary btn-sm" onClick={() => onNavigate('Account Requests')}>Review</button>
                </div>
              ))}
            </div>
          ) : (
            <EmptyState title="Queue clear" description="No pending account requests." />
          )}
        </article>

        <article className="panel">
          <div className="panel-head">
            <div><span className="eyebrow">Governance</span><h3>Recent Operational Events</h3></div>
            <button type="button" className="link-btn" onClick={() => onNavigate('Audit Logs')}>Audit logs</button>
          </div>
          {recentAudit.length ? (
            <div className="txn-list">
              {recentAudit.slice(0, 5).map((entry) => (
                <div className="txn-row" key={entry.id}>
                  <div>
                    <b>{entry.action.replaceAll('_', ' ')}</b>
                    <small>{entry.details || '—'} · {formatDateTime(entry.createdAt)}</small>
                  </div>
                </div>
              ))}
            </div>
          ) : (
            <EmptyState title="No audit events yet" description="Administrative actions will be logged here." />
          )}
        </article>
      </section>

      <section className="grid-2">
        <article className="panel">
          <div className="panel-head">
            <div><span className="eyebrow">Onboarding</span><h3>Recent Customers</h3></div>
            <button type="button" className="link-btn" onClick={() => onNavigate('Customers')}>Manage</button>
          </div>
          {overview.recentRegistrations?.length ? (
            <div className="txn-list">
              {overview.recentRegistrations.slice(0, 5).map((c) => (
                <div className="txn-row" key={c.id}>
                  <div className="txn-row-left">
                    <span className="avatar avatar-sm"><span className="avatar-initials">{initials(c.fullName)}</span></span>
                    <div className="txn-meta">
                      <b>{c.fullName}</b>
                      <small>{c.email} · {c.accountCount} accounts</small>
                    </div>
                  </div>
                  <div className="txn-row-right">
                    <StatusBadge status={c.status} />
                    <button type="button" className="link-btn" onClick={() => onSelectCustomer(c.id)}>Open</button>
                  </div>
                </div>
              ))}
            </div>
          ) : (
            <EmptyState title="No registrations" description="New customer sign-ups appear here." />
          )}
        </article>

        <article className="panel">
          <div className="panel-head">
            <div><span className="eyebrow">Ledger</span><h3>Latest Transactions</h3></div>
            <button type="button" className="link-btn" onClick={() => onNavigate('Transactions')}>Full ledger</button>
          </div>
          {recentTxns.length ? (
            <div className="txn-list">
              {recentTxns.slice(0, 5).map((t) => {
                const credit = isCredit(t.transactionType)
                return (
                  <div className="txn-row" key={t.transactionId}>
                    <div>
                      <b>{t.transactionType}</b>
                      <small>{shortMask(t.accountNumber)} · {formatDateTime(t.transactionDate)}</small>
                    </div>
                    <div className="txn-row-right">
                      <strong className={`tabular ${credit ? 'text-success' : ''}`}>{credit ? '+' : '−'}{money(t.amount)}</strong>
                      <button type="button" className="icon-btn" onClick={() => onOpenReceipt(t.transactionId)} aria-label="View receipt">
                        <Icon.FileText size={14} />
                      </button>
                    </div>
                  </div>
                )
              })}
            </div>
          ) : (
            <EmptyState title="No transactions" description="Posted ledger activity will show here." />
          )}
        </article>
      </section>
    </div>
  )
}

function AdminRequestsView({ requests, busy, onReview }) {
  const [filter, setFilter] = useState('ALL')
  const [selected, setSelected] = useState(null)
  const [action, setAction] = useState('approve')
  const [openingDeposit, setOpeningDeposit] = useState('0')
  const [fundsVerified, setFundsVerified] = useState(false)
  const [reviewNote, setReviewNote] = useState('')
  const [error, setError] = useState('')

  const visible = requests.filter((r) => filter === 'ALL' || r.status === filter)

  const openModal = (req, nextAction) => {
    setSelected(req)
    setAction(nextAction)
    setOpeningDeposit('0')
    setFundsVerified(false)
    setReviewNote('')
    setError('')
  }

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    try {
      if (action === 'approve') {
        await onReview(selected, 'approve', {
          openingDeposit: selected.requestType === 'OPEN_ACCOUNT' ? Number(openingDeposit || 0) : undefined,
          fundsVerified: selected.requestType === 'OPEN_ACCOUNT' ? (Number(openingDeposit || 0) === 0 || fundsVerified) : true,
          reason: reviewNote.trim(),
        })
      } else {
        await onReview(selected, 'reject', { reason: reviewNote.trim() })
      }
      setSelected(null)
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <div className="form-stack animate-in">
      <PageHeader eyebrow="Workflow Queue" title="Account Requests" description="Review new account applications and customer status-change requests." />
      <section className="panel">
        <div className="pill-tabs" style={{ marginBottom: 14 }}>
          {['ALL', 'PENDING', 'APPROVED', 'REJECTED', 'CANCELLED'].map((s) => (
            <button key={s} type="button" className={`pill-tab${filter === s ? ' active' : ''}`} onClick={() => setFilter(s)}>{s}</button>
          ))}
        </div>
        {visible.length ? (
          <div className="table-wrap">
            <table className="data-table">
              <thead><tr><th>ID</th><th>Customer</th><th>Request</th><th>Date</th><th>Status</th><th /></tr></thead>
              <tbody>
                {visible.map((r) => (
                  <tr key={r.id}>
                    <td className="mono">#{r.id}</td>
                    <td><b>{r.customerName}</b><small>{r.customerEmail}</small></td>
                    <td>
                      <b>{r.requestType === 'OPEN_ACCOUNT' ? `Open ${r.accountType}` : `Set ${r.requestedStatus}`}</b>
                      {r.accountNumber && <small className="mono">{r.accountNumber}</small>}
                      {r.reason && <small>{r.reason}</small>}
                    </td>
                    <td>{formatDate(r.createdAt)}</td>
                    <td><StatusBadge status={r.status} /></td>
                    <td className="align-right">
                      {r.status === 'PENDING' ? (
                        <div className="row-actions" style={{ justifyContent: 'flex-end' }}>
                          <button type="button" className="btn btn-success btn-sm" onClick={() => openModal(r, 'approve')}>Approve</button>
                          <button type="button" className="btn btn-danger btn-sm" onClick={() => openModal(r, 'reject')}>Reject</button>
                        </div>
                      ) : (
                        <small>{r.reviewNote || 'Reviewed'}</small>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <EmptyState title="No matching requests" description="Try switching the status filter." />
        )}
      </section>

      {selected && (
        <Modal title={action === 'approve' ? 'Approve Request' : 'Reject Request'} eyebrow={`Request #${selected.id}`} onClose={() => setSelected(null)} size="sm">
          {error && <div className="alert alert-error">{error}</div>}
          <form className="form-stack" onSubmit={submit}>
            {action === 'approve' && selected.requestType === 'OPEN_ACCOUNT' && (
              <>
                <Field label="Opening deposit (INR, optional)">
                  <input type="number" min="0" step="0.01" value={openingDeposit} onChange={(e) => setOpeningDeposit(e.target.value)} />
                </Field>
                {Number(openingDeposit || 0) > 0 && (
                  <label className="checkbox-row">
                    <input type="checkbox" required checked={fundsVerified} onChange={(e) => setFundsVerified(e.target.checked)} />
                    <span>I confirm the opening funds have been received and verified.</span>
                  </label>
                )}
              </>
            )}
            <Field label="Review note (required)">
              <textarea required maxLength={255} placeholder="Record the reason or verification note…" value={reviewNote} onChange={(e) => setReviewNote(e.target.value)} />
            </Field>
            <div className="modal-actions">
              <button type="button" className="btn btn-secondary" onClick={() => setSelected(null)}>Cancel</button>
              <button type="submit" className={`btn ${action === 'approve' ? 'btn-primary' : 'btn-danger'}`} disabled={busy}>
                {busy ? 'Saving…' : (action === 'approve' ? 'Confirm approval' : 'Confirm rejection')}
              </button>
            </div>
          </form>
        </Modal>
      )}
    </div>
  )
}

function AdminCustomersView({
  users, query, status, selected, legacyAccounts, bankSettings, busy,
  onQueryChange, onStatusChange, onSearch, onSelect, onUserStatus,
  onUpdateCustomer, onOpenAccount, onLinkAccount, onAccountStatus, onAccountClose, onOpenReceipt,
}) {
  const [opening, setOpening] = useState(false)
  const [editing, setEditing] = useState(false)
  const [statusModal, setStatusModal] = useState(null)
  const [statusReason, setStatusReason] = useState('')
  const [legacyNumber, setLegacyNumber] = useState('')

  const submitSearch = (e) => {
    e.preventDefault()
    onSearch(query, status)
  }

  const submitStatusChange = async (e) => {
    e.preventDefault()
    if (!statusModal) return
    await onUserStatus(statusModal.id, statusModal.nextStatus, statusReason.trim())
    setStatusModal(null)
    setStatusReason('')
  }

  return (
    <div className="form-stack animate-in">
      <PageHeader eyebrow="Customer Directory" title="Customers" description="Search customer profiles, inspect accounts, suspend/reactivate access with recorded reasons." />

      <section className="panel">
        <form className="filter-bar" role="search" onSubmit={submitSearch}>
          <input
            aria-label="Search users"
            placeholder="Search name, email, mobile, ID, or account number…"
            value={query}
            onChange={(e) => onQueryChange(e.target.value)}
            disabled={busy}
          />
          <select aria-label="Filter users by status" value={status} onChange={(e) => onStatusChange(e.target.value)} disabled={busy}>
            <option value="">All statuses</option>
            <option value="PENDING">Pending</option>
            <option value="ACTIVE">Active</option>
            <option value="DISABLED">Disabled</option>
          </select>
          <button type="submit" className="btn btn-primary" disabled={busy}>Search</button>
          <button type="button" className="btn btn-secondary" disabled={busy || (!query && !status)} onClick={() => { onQueryChange(''); onStatusChange(''); onSearch('', '') }}>Clear</button>
        </form>

        {users.length ? (
          <div className="table-wrap">
            <table className="data-table">
              <thead><tr><th>Customer</th><th>Mobile</th><th>Accounts</th><th>Joined</th><th>Status</th><th /></tr></thead>
              <tbody>
                {users.map((u) => (
                  <tr key={u.id}>
                    <td><b>{u.fullName}</b><small>{u.email} · ID #{u.id}</small></td>
                    <td className="mono">{u.mobile}</td>
                    <td className="tabular">{u.accountCount}</td>
                    <td>{formatDate(u.createdAt)}</td>
                    <td><StatusBadge status={u.status} /></td>
                    <td className="align-right">
                      <button type="button" className="btn btn-secondary btn-sm" onClick={() => onSelect(u.id)}>View details</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <EmptyState icon={<Icon.Users size={24} />} title="No customers found" description="Try searching with a different name, email, or account number." />
        )}
      </section>

      {selected && (
        <section className="panel admin-detail-panel form-stack">
          <div className="panel-head" style={{ marginBottom: 0 }}>
            <div>
              <span className="eyebrow">Customer Profile · ID #{selected.user.id}</span>
              <h3>{selected.user.fullName}</h3>
              <p>{selected.user.email} · {selected.user.mobile}</p>
            </div>
            <StatusBadge status={selected.user.status} />
          </div>

          <div className="row-actions">
            <button type="button" className="btn btn-secondary btn-sm" onClick={() => setEditing(true)} disabled={busy}>Edit details</button>
            {selected.user.status === 'ACTIVE' ? (
              <button type="button" className="btn btn-danger btn-sm" onClick={() => { setStatusModal({ id: selected.user.id, nextStatus: 'DISABLED' }); setStatusReason('') }} disabled={busy}>
                Suspend access
              </button>
            ) : (
              <button type="button" className="btn btn-success btn-sm" onClick={() => { setStatusModal({ id: selected.user.id, nextStatus: 'ACTIVE' }); setStatusReason('') }} disabled={busy}>
                Activate access
              </button>
            )}
            <button type="button" className="btn btn-primary btn-sm" onClick={() => setOpening(true)} disabled={busy || selected.user.status !== 'ACTIVE'}>
              Open account
            </button>
          </div>

          <div>
            <span className="eyebrow">Linked Bank Accounts</span>
            {selected.accounts?.length ? (
              <div className="form-stack" style={{ marginTop: 10, gap: 10 }}>
                {selected.accounts.map((account) => (
                  <div key={account.accountNumber} className="beneficiary-card">
                    <div>
                      <b>{account.accountType} · <span className="mono">{account.accountNumber}</span></b>
                      <small className="tabular">Balance: {money(account.balance)} · Status: {accountStatusLabel(account.status)}</small>
                    </div>
                    {account.status !== 'CLOSED' && (
                      <div className="row-actions">
                        <select
                          aria-label={`Set status for ${account.accountNumber}`}
                          value={accountStatusLabel(account.status)}
                          style={{ width: 'auto' }}
                          disabled={busy}
                          onChange={(e) => onAccountStatus(account, e.target.value)}
                        >
                          <option value="ACTIVE">Active</option>
                          <option value="FROZEN">Frozen</option>
                          <option value="INACTIVE">Inactive</option>
                        </select>
                        <button
                          type="button"
                          className="btn btn-danger btn-sm"
                          disabled={busy || Number(account.balance) !== 0}
                          onClick={() => onAccountClose(account)}
                        >
                          Close
                        </button>
                      </div>
                    )}
                  </div>
                ))}
              </div>
            ) : (
              <p className="page-desc">No accounts linked yet.</p>
            )}
          </div>

          {legacyAccounts.length > 0 && (
            <div className="filter-bar" style={{ marginBottom: 0 }}>
              <Field label="Link verified legacy account">
                <select value={legacyNumber} onChange={(e) => setLegacyNumber(e.target.value)}>
                  <option value="">Select unlinked account</option>
                  {legacyAccounts.map((a) => (
                    <option key={a.accountNumber} value={a.accountNumber}>
                      {a.accountNumber} · {a.name} ({money(a.balance)})
                    </option>
                  ))}
                </select>
              </Field>
              <button type="button" className="btn btn-secondary" disabled={!legacyNumber || busy} onClick={() => onLinkAccount(selected.user.id, legacyNumber)}>
                Link account
              </button>
            </div>
          )}

          <div>
            <span className="eyebrow">Account Activity</span>
            {selected.transactions?.length ? (
              <div className="table-wrap" style={{ marginTop: 8 }}>
                <table className="data-table">
                  <thead><tr><th>Ref</th><th>Account</th><th>Type</th><th>Date</th><th className="align-right">Amount</th><th /></tr></thead>
                  <tbody>
                    {selected.transactions.slice(0, 15).map((t) => {
                      const credit = isCredit(t.transactionType)
                      return (
                        <tr key={t.transactionId}>
                          <td className="mono">{t.transactionId}</td>
                          <td className="mono">{t.accountNumber}</td>
                          <td>{t.transactionType}</td>
                          <td>{formatDateTime(t.transactionDate)}</td>
                          <td className={`align-right tabular ${credit ? 'text-success' : ''}`}>{credit ? '+' : '−'}{money(t.amount)}</td>
                          <td className="align-right"><button type="button" className="link-btn" onClick={() => onOpenReceipt(t.transactionId)}>Receipt</button></td>
                        </tr>
                      )
                    })}
                  </tbody>
                </table>
              </div>
            ) : (
              <p className="page-desc">No transactions for this customer.</p>
            )}
          </div>
        </section>
      )}

      {opening && selected && (
        <OpenAccountModal
          customer={selected.user}
          bankSettings={bankSettings}
          busy={busy}
          onClose={() => setOpening(false)}
          onSave={async (details) => { await onOpenAccount(selected.user.id, details); setOpening(false) }}
        />
      )}

      {editing && selected && (
        <Modal title="Edit Customer Details" eyebrow="Customer Record" onClose={() => setEditing(false)} size="sm">
          <CustomerEditForm
            user={selected.user}
            busy={busy}
            onClose={() => setEditing(false)}
            onSave={async (details) => { await onUpdateCustomer(selected.user.id, details); setEditing(false) }}
          />
        </Modal>
      )}

      {statusModal && (
        <Modal title={statusModal.nextStatus === 'ACTIVE' ? 'Activate Customer' : 'Suspend Customer'} eyebrow="Access Governance" onClose={() => setStatusModal(null)} size="sm">
          <form className="form-stack" onSubmit={submitStatusChange}>
            <Field label="Reason (recorded in audit log)">
              <textarea required={statusModal.nextStatus === 'DISABLED'} maxLength={255} placeholder="State the reason for this access change…" value={statusReason} onChange={(e) => setStatusReason(e.target.value)} />
            </Field>
            <div className="modal-actions">
              <button type="button" className="btn btn-secondary" onClick={() => setStatusModal(null)}>Cancel</button>
              <button type="submit" className={`btn ${statusModal.nextStatus === 'ACTIVE' ? 'btn-primary' : 'btn-danger'}`} disabled={busy}>
                Confirm
              </button>
            </div>
          </form>
        </Modal>
      )}
    </div>
  )
}

function CustomerEditForm({ user, busy, onClose, onSave }) {
  const [fullName, setFullName] = useState(user.fullName)
  const [mobile, setMobile] = useState(user.mobile)
  const [error, setError] = useState('')
  const submit = async (e) => {
    e.preventDefault()
    setError('')
    try {
      await onSave({ fullName: fullName.trim(), mobile: mobile.trim() })
    } catch (err) {
      setError(err.message)
    }
  }
  return (
    <form className="form-stack" onSubmit={submit}>
      {error && <div className="alert alert-error">{error}</div>}
      <Field label="Full name"><input required maxLength={100} value={fullName} onChange={(e) => setFullName(e.target.value)} /></Field>
      <Field label="Mobile number"><input required pattern="[0-9]{10}" maxLength={10} value={mobile} onChange={(e) => setMobile(e.target.value)} /></Field>
      <Field label="Email address"><input value={user.email} disabled /></Field>
      <div className="modal-actions">
        <button type="button" className="btn btn-secondary" onClick={onClose}>Cancel</button>
        <button type="submit" className="btn btn-primary" disabled={busy}>Save changes</button>
      </div>
    </form>
  )
}

function OpenAccountModal({ customer, bankSettings, busy, onClose, onSave }) {
  const types = bankSettings?.supportedAccountTypes?.length
    ? bankSettings.supportedAccountTypes
    : ['SAVINGS', 'CURRENT', 'SALARY']
  const [accountType, setAccountType] = useState(types[0])
  const [openingDeposit, setOpeningDeposit] = useState('0')
  const [fundingVerified, setFundingVerified] = useState(false)
  const [error, setError] = useState('')

  const submit = async (e) => {
    e.preventDefault()
    setError('')
    try {
      await onSave({
        accountType,
        openingDeposit: Number(openingDeposit || 0),
        fundingVerified: Number(openingDeposit || 0) === 0 || fundingVerified,
      })
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <Modal title="Open Account" eyebrow={customer.fullName} onClose={onClose} size="sm">
      {error && <div className="alert alert-error">{error}</div>}
      <form className="form-stack" onSubmit={submit}>
        <Field label="Account type">
          <select value={accountType} onChange={(e) => setAccountType(e.target.value)}>
            {types.map((t) => <option key={t} value={t}>{t}</option>)}
          </select>
        </Field>
        <Field label="Opening deposit (INR, optional)">
          <input type="number" min="0" step="0.01" value={openingDeposit} onChange={(e) => setOpeningDeposit(e.target.value)} />
        </Field>
        {Number(openingDeposit || 0) > 0 && (
          <label className="checkbox-row">
            <input type="checkbox" required checked={fundingVerified} onChange={(e) => setFundingVerified(e.target.checked)} />
            <span>I confirm the opening funds have been received and verified.</span>
          </label>
        )}
        <div className="modal-actions">
          <button type="button" className="btn btn-secondary" onClick={onClose}>Cancel</button>
          <button type="submit" className="btn btn-primary" disabled={busy}>{busy ? 'Opening…' : 'Open account'}</button>
        </div>
      </form>
    </Modal>
  )
}

function QuickOpenAccountModal({ users, bankSettings, busy, onClose, onSearch, onOpen }) {
  const [query, setQuery] = useState('')
  const [chosen, setChosen] = useState(null)
  const activeUsers = users.filter((u) => u.status === 'ACTIVE'
    && `${u.fullName} ${u.email} ${u.mobile}`.toLowerCase().includes(query.trim().toLowerCase()))

  if (chosen) {
    return <OpenAccountModal customer={chosen} bankSettings={bankSettings} busy={busy} onClose={onClose} onSave={(d) => onOpen(chosen.id, d)} />
  }
  return (
    <Modal title="Select Customer" eyebrow="Open Account" onClose={onClose} size="md">
      <form className="filter-bar" onSubmit={(e) => { e.preventDefault(); onSearch(query, 'ACTIVE') }}>
        <input placeholder="Search active customers…" value={query} onChange={(e) => setQuery(e.target.value)} />
        <button type="submit" className="btn btn-secondary">Search</button>
      </form>
      <div className="txn-list">
        {activeUsers.slice(0, 8).map((u) => (
          <div key={u.id} className="txn-row">
            <div><b>{u.fullName}</b><small>{u.email}</small></div>
            <button type="button" className="btn btn-primary btn-sm" onClick={() => setChosen(u)}>Select</button>
          </div>
        ))}
        {!activeUsers.length && <EmptyState title="No active customers" description="Activate a customer first in Customers." />}
      </div>
    </Modal>
  )
}

function AdminAccountsView({ overview, onNotify, onRefreshOverview }) {
  const [filters, setFilters] = useState({ query: '', status: '', type: '' })
  const [accounts, setAccounts] = useState([])
  const [loading, setLoading] = useState(true)
  const [limitsModal, setLimitsModal] = useState(null)
  const [adjustModal, setAdjustModal] = useState(null)
  const [limitsForm, setLimitsForm] = useState({ minBalanceOverride: '', dailyWithdrawalLimit: '', dailyTransferLimit: '', reason: '' })
  const [adjustForm, setAdjustForm] = useState({ direction: 'CREDIT', amount: '', reason: '' })
  const [saving, setSaving] = useState(false)

  const load = async (f = filters) => {
    setLoading(true)
    try {
      setAccounts(await api.adminAccounts(f))
    } catch (err) {
      onNotify(err.message, 'error')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    load()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  const changeStatus = async (account, nextStatus) => {
    setSaving(true)
    try {
      await api.adminSetAccountStatus(account.accountNumber, nextStatus, `Status updated via Accounts console`)
      onNotify(`Account ${account.accountNumber} set to ${nextStatus}.`)
      await Promise.all([load(), onRefreshOverview()])
    } catch (err) {
      onNotify(err.message, 'error')
    } finally {
      setSaving(false)
    }
  }

  const closeAccount = async (account) => {
    if (!window.confirm(`Close account ${account.accountNumber}? Historical ledger records are preserved.`)) return
    setSaving(true)
    try {
      await api.adminCloseAccount(account.accountNumber)
      onNotify('Account closed.')
      await Promise.all([load(), onRefreshOverview()])
    } catch (err) {
      onNotify(err.message, 'error')
    } finally {
      setSaving(false)
    }
  }

  const openLimits = (account) => {
    setLimitsModal(account)
    setLimitsForm({
      minBalanceOverride: account.minBalanceOverride ?? '',
      dailyWithdrawalLimit: account.dailyWithdrawalLimitOverride ?? '',
      dailyTransferLimit: account.dailyTransferLimitOverride ?? '',
      reason: '',
    })
  }

  const saveLimits = async (e) => {
    e.preventDefault()
    setSaving(true)
    try {
      await api.adminUpdateAccountLimits(limitsModal.accountNumber, {
        minBalanceOverride: limitsForm.minBalanceOverride === '' ? null : Number(limitsForm.minBalanceOverride),
        dailyWithdrawalLimit: limitsForm.dailyWithdrawalLimit === '' ? null : Number(limitsForm.dailyWithdrawalLimit),
        dailyTransferLimit: limitsForm.dailyTransferLimit === '' ? null : Number(limitsForm.dailyTransferLimit),
        reason: limitsForm.reason.trim(),
      })
      setLimitsModal(null)
      onNotify('Account limits updated.')
      await load()
    } catch (err) {
      onNotify(err.message, 'error')
    } finally {
      setSaving(false)
    }
  }

  const saveAdjustment = async (e) => {
    e.preventDefault()
    setSaving(true)
    try {
      await api.adminAdjustBalance(adjustModal.accountNumber, {
        direction: adjustForm.direction,
        amount: Number(adjustForm.amount),
        reason: adjustForm.reason.trim(),
      })
      setAdjustModal(null)
      setAdjustForm({ direction: 'CREDIT', amount: '', reason: '' })
      onNotify('Ledger adjustment recorded.')
      await Promise.all([load(), onRefreshOverview()])
    } catch (err) {
      onNotify(err.message, 'error')
    } finally {
      setSaving(false)
    }
  }

  return (
    <div className="form-stack animate-in">
      <PageHeader eyebrow="Account Governance" title="Accounts" description="Manage all bank accounts, configure per-account limits, freeze/unfreeze, or post audited ledger adjustments." />

      <section className="grid-4">
        <article className="stat-card"><span className="stat-label">Total Accounts</span><strong className="stat-value tabular">{countFormat(overview?.totalBankAccounts)}</strong></article>
        <article className="stat-card"><span className="stat-label">Active</span><strong className="stat-value tabular text-success">{countFormat(overview?.activeAccounts)}</strong></article>
        <article className="stat-card"><span className="stat-label">Frozen</span><strong className="stat-value tabular">{countFormat(overview?.frozenAccounts)}</strong></article>
        <article className="stat-card"><span className="stat-label">Closed</span><strong className="stat-value tabular">{countFormat(overview?.closedAccounts)}</strong></article>
      </section>

      <section className="panel">
        <form className="filter-bar" onSubmit={(e) => { e.preventDefault(); load(filters) }}>
          <input placeholder="Search account number or owner…" value={filters.query} onChange={(e) => setFilters((p) => ({ ...p, query: e.target.value }))} />
          <select value={filters.type} onChange={(e) => setFilters((p) => ({ ...p, type: e.target.value }))}>
            <option value="">All types</option>
            <option value="SAVINGS">Savings</option>
            <option value="CURRENT">Current</option>
            <option value="SALARY">Salary</option>
          </select>
          <select value={filters.status} onChange={(e) => setFilters((p) => ({ ...p, status: e.target.value }))}>
            <option value="">All statuses</option>
            <option value="ACTIVE">Active</option>
            <option value="FROZEN">Frozen</option>
            <option value="INACTIVE">Inactive</option>
            <option value="CLOSED">Closed</option>
          </select>
          <button type="submit" className="btn btn-primary">Apply</button>
        </form>

        {loading ? <Skeleton rows={5} height={24} /> : accounts.length ? (
          <div className="table-wrap">
            <table className="data-table">
              <thead><tr><th>Account</th><th>Owner</th><th>Type</th><th>Balance</th><th>Limits (Min / W / T)</th><th>Status</th><th /></tr></thead>
              <tbody>
                {accounts.map((a) => (
                  <tr key={a.accountNumber}>
                    <td><b className="mono">{a.accountNumber}</b><small>Opened {formatDate(a.openedAt)}</small></td>
                    <td><b>{a.ownerName || '—'}</b><small>{a.ownerEmail || '—'}</small></td>
                    <td>{a.accountType}</td>
                    <td className="tabular"><strong>{money(a.balance)}</strong></td>
                    <td className="tabular"><small>{money(a.effectiveMinBalance)} / {money(a.effectiveDailyWithdrawalLimit)} / {money(a.effectiveDailyTransferLimit)}</small></td>
                    <td><StatusBadge status={accountStatusLabel(a.status)} /></td>
                    <td className="align-right">
                      {a.status !== 'CLOSED' && (
                        <div className="row-actions" style={{ justifyContent: 'flex-end' }}>
                          <button type="button" className="btn btn-secondary btn-sm" onClick={() => openLimits(a)}>Limits</button>
                          <button type="button" className="btn btn-secondary btn-sm" onClick={() => setAdjustModal(a)}>Adjust</button>
                          <button type="button" className={`btn btn-sm ${a.status === 'ACTIVE' ? 'btn-danger' : 'btn-success'}`} disabled={saving} onClick={() => changeStatus(a, a.status === 'ACTIVE' ? 'FROZEN' : 'ACTIVE')}>
                            {a.status === 'ACTIVE' ? 'Freeze' : 'Unfreeze'}
                          </button>
                          <button type="button" className="btn btn-ghost btn-sm" disabled={saving || Number(a.balance) !== 0} onClick={() => closeAccount(a)}>Close</button>
                        </div>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <EmptyState title="No accounts match" description="Adjust your search or filters." />
        )}
      </section>

      {limitsModal && (
        <Modal title="Configure Account Limits" eyebrow={limitsModal.accountNumber} onClose={() => setLimitsModal(null)} size="sm">
          <form className="form-stack" onSubmit={saveLimits}>
            <Field label="Minimum balance override (blank = bank default)">
              <input type="number" min="0" step="0.01" value={limitsForm.minBalanceOverride} onChange={(e) => setLimitsForm((p) => ({ ...p, minBalanceOverride: e.target.value }))} />
            </Field>
            <Field label="Daily withdrawal limit override">
              <input type="number" min="1" step="0.01" value={limitsForm.dailyWithdrawalLimit} onChange={(e) => setLimitsForm((p) => ({ ...p, dailyWithdrawalLimit: e.target.value }))} />
            </Field>
            <Field label="Daily transfer limit override">
              <input type="number" min="1" step="0.01" value={limitsForm.dailyTransferLimit} onChange={(e) => setLimitsForm((p) => ({ ...p, dailyTransferLimit: e.target.value }))} />
            </Field>
            <Field label="Reason (required, logged in audit trail)">
              <input required minLength={5} maxLength={255} value={limitsForm.reason} onChange={(e) => setLimitsForm((p) => ({ ...p, reason: e.target.value }))} />
            </Field>
            <div className="modal-actions">
              <button type="button" className="btn btn-secondary" onClick={() => setLimitsModal(null)}>Cancel</button>
              <button type="submit" className="btn btn-primary" disabled={saving}>Save limits</button>
            </div>
          </form>
        </Modal>
      )}

      {adjustModal && (
        <Modal title="Audited Ledger Adjustment" eyebrow={`${adjustModal.accountNumber} · Balance ${money(adjustModal.balance)}`} onClose={() => setAdjustModal(null)} size="sm">
          <p className="sim-note"><Icon.Shield size={14} /><span>Creates an append-only ledger adjustment entry and records an audit log. Existing transactions are never modified.</span></p>
          <form className="form-stack" onSubmit={saveAdjustment}>
            <Field label="Direction">
              <select value={adjustForm.direction} onChange={(e) => setAdjustForm((p) => ({ ...p, direction: e.target.value }))}>
                <option value="CREDIT">Credit (+)</option>
                <option value="DEBIT">Debit (−)</option>
              </select>
            </Field>
            <Field label="Amount (INR)">
              <input type="number" required min="0.01" step="0.01" value={adjustForm.amount} onChange={(e) => setAdjustForm((p) => ({ ...p, amount: e.target.value }))} />
            </Field>
            <Field label="Reason (required)">
              <textarea required minLength={5} maxLength={220} placeholder="Explain the accounting reason for this adjustment…" value={adjustForm.reason} onChange={(e) => setAdjustForm((p) => ({ ...p, reason: e.target.value }))} />
            </Field>
            <div className="modal-actions">
              <button type="button" className="btn btn-secondary" onClick={() => setAdjustModal(null)}>Cancel</button>
              <button type="submit" className="btn btn-primary" disabled={saving}>Post adjustment</button>
            </div>
          </form>
        </Modal>
      )}
    </div>
  )
}

function AdminTransactionsView({ onOpenReceipt }) {
  const [filters, setFilters] = useState({ query: '', type: 'ALL', accountNumber: '', fromDate: '', toDate: '' })
  const [page, setPage] = useState(0)
  const [data, setData] = useState({ items: [], page: 0, size: 12, totalElements: 0, totalPages: 1, totalCredits: 0, totalDebits: 0 })
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    let active = true
    const load = async () => {
      setLoading(true)
      try {
        const res = await api.adminTransactions({ ...filters, page, size: 12 })
        if (active) setData(res)
      } finally {
        if (active) setLoading(false)
      }
    }
    load()
    return () => { active = false }
  }, [filters, page])

  const update = (k, v) => { setPage(0); setFilters((p) => ({ ...p, [k]: v })) }

  return (
    <div className="form-stack animate-in">
      <PageHeader
        eyebrow="Ledger Audit"
        title="Transactions"
        description="Complete read-only ledger search across all customer accounts with authorized CSV export."
        actions={(
          <a className="btn btn-secondary btn-sm" href={api.adminExportTransactionsUrl(filters)}>
            <Icon.Download size={14} /> Export CSV Report
          </a>
        )}
      />

      <section className="panel">
        <div className="filter-bar">
          <input placeholder="Search ref or description…" value={filters.query} onChange={(e) => update('query', e.target.value)} />
          <input placeholder="Account number…" value={filters.accountNumber} onChange={(e) => update('accountNumber', e.target.value)} />
          <select value={filters.type} onChange={(e) => update('type', e.target.value)}>
            <option value="ALL">All types</option>
            <option value="DEPOSIT">Deposit</option>
            <option value="WITHDRAW">Withdraw</option>
            <option value="TRANSFER IN">Transfer In</option>
            <option value="TRANSFER OUT">Transfer Out</option>
            <option value="LEDGER ADJUSTMENT CR">Adjustment CR</option>
            <option value="LEDGER ADJUSTMENT DR">Adjustment DR</option>
          </select>
          <Field label="From"><input type="date" value={filters.fromDate} onChange={(e) => update('fromDate', e.target.value)} /></Field>
          <Field label="To"><input type="date" value={filters.toDate} onChange={(e) => update('toDate', e.target.value)} /></Field>
        </div>

        {loading ? <Skeleton rows={6} height={22} /> : data.items.length ? (
          <div className="table-wrap">
            <table className="data-table">
              <thead><tr><th>Reference</th><th>Account</th><th>Type</th><th>Date</th><th className="align-right">Amount</th><th className="align-right">Balance</th><th /></tr></thead>
              <tbody>
                {data.items.map((t) => {
                  const credit = isCredit(t.transactionType)
                  return (
                    <tr key={t.transactionId}>
                      <td><b className="mono">{t.transactionId}</b><small>{t.description || '—'}</small></td>
                      <td className="mono">{t.accountNumber}</td>
                      <td><StatusBadge status={credit ? 'ACTIVE' : 'INFO'} label={t.transactionType} /></td>
                      <td>{formatDateTime(t.transactionDate)}</td>
                      <td className={`align-right tabular ${credit ? 'text-success' : ''}`}><strong>{credit ? '+' : '−'}{money(t.amount)}</strong></td>
                      <td className="align-right tabular">{money(t.balanceAfter)}</td>
                      <td className="align-right"><button type="button" className="link-btn" onClick={() => onOpenReceipt(t.transactionId)}>Details</button></td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        ) : (
          <EmptyState title="No ledger entries match" description="Try broadening your search filters." />
        )}

        <Pagination page={data.page} totalPages={data.totalPages} totalElements={data.totalElements} size={data.size} onPageChange={setPage} />
      </section>
    </div>
  )
}

function AdminSettingsView({ onSettingsUpdated, onNotify }) {
  const [form, setForm] = useState(null)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    api.adminSettings().then(setForm).catch((err) => setError(err.message))
  }, [])

  if (!form) return <section className="panel"><Skeleton rows={6} height={24} /></section>

  const toggleType = (type) => {
    setForm((prev) => {
      const exists = prev.supportedAccountTypes.includes(type)
      const next = exists
        ? prev.supportedAccountTypes.filter((t) => t !== type)
        : [...prev.supportedAccountTypes, type]
      return { ...prev, supportedAccountTypes: next }
    })
  }

  const submit = async (e) => {
    e.preventDefault()
    setError('')
    setSaving(true)
    try {
      const updated = await api.adminUpdateSettings({
        ...form,
        savingsMinBalance: Number(form.savingsMinBalance),
        currentMinBalance: Number(form.currentMinBalance),
        salaryMinBalance: Number(form.salaryMinBalance),
        maxDepositAmount: Number(form.maxDepositAmount),
        maxWithdrawalAmount: Number(form.maxWithdrawalAmount),
        maxTransferAmount: Number(form.maxTransferAmount),
        dailyWithdrawalLimit: Number(form.dailyWithdrawalLimit),
        dailyTransferLimit: Number(form.dailyTransferLimit),
      })
      setForm(updated)
      onSettingsUpdated(updated)
      onNotify('Bank settings saved and audited.')
    } catch (err) {
      setError(err.message)
    } finally {
      setSaving(false)
    }
  }

  return (
    <form className="form-stack animate-in" onSubmit={submit}>
      <PageHeader
        eyebrow="Platform Governance"
        title="Bank Settings"
        description="Configure branding, enabled account types, minimum balances, transaction limits, and notices."
        actions={<button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Saving…' : 'Save settings'}</button>}
      />

      {error && <div className="alert alert-error">{error}</div>}

      <section className="panel form-stack">
        <div><span className="eyebrow">Identity</span><h3 style={{ margin: '3px 0 0' }}>Branding & Notices</h3></div>
        <div className="form-row-2">
          <Field label="Bank display name"><input required maxLength={100} value={form.bankName} onChange={(e) => setForm((p) => ({ ...p, bankName: e.target.value }))} /></Field>
          <Field label="Tagline"><input required maxLength={160} value={form.tagline} onChange={(e) => setForm((p) => ({ ...p, tagline: e.target.value }))} /></Field>
        </div>
        <Field label="Operational notice banner (optional, visible to customers)">
          <textarea maxLength={500} placeholder="e.g. Scheduled maintenance Sunday 02:00–03:00 IST." value={form.operationalNotice || ''} onChange={(e) => setForm((p) => ({ ...p, operationalNotice: e.target.value }))} />
        </Field>
      </section>

      <section className="panel form-stack">
        <div><span className="eyebrow">Account Products</span><h3 style={{ margin: '3px 0 0' }}>Supported Types & Opening Rules</h3></div>
        <div className="row-actions">
          {['SAVINGS', 'CURRENT', 'SALARY'].map((type) => (
            <label key={type} className="checkbox-row" style={{ background: 'var(--surface-muted)', padding: '10px 14px', borderRadius: 10, border: '1px solid var(--border)' }}>
              <input type="checkbox" checked={form.supportedAccountTypes.includes(type)} onChange={() => toggleType(type)} />
              <span><b>{type}</b></span>
            </label>
          ))}
        </div>
        <label className="checkbox-row">
          <input type="checkbox" checked={form.requireAdminApprovalForAccounts} onChange={(e) => setForm((p) => ({ ...p, requireAdminApprovalForAccounts: e.target.checked }))} />
          <span>Require administrator approval for new customer account requests</span>
        </label>
      </section>

      <section className="panel form-stack">
        <div><span className="eyebrow">Policies</span><h3 style={{ margin: '3px 0 0' }}>Minimum Balances & Limits (INR)</h3></div>
        <div className="grid-3">
          <Field label="Savings min balance"><input type="number" min="0" step="0.01" required value={form.savingsMinBalance} onChange={(e) => setForm((p) => ({ ...p, savingsMinBalance: e.target.value }))} /></Field>
          <Field label="Current min balance"><input type="number" min="0" step="0.01" required value={form.currentMinBalance} onChange={(e) => setForm((p) => ({ ...p, currentMinBalance: e.target.value }))} /></Field>
          <Field label="Salary min balance"><input type="number" min="0" step="0.01" required value={form.salaryMinBalance} onChange={(e) => setForm((p) => ({ ...p, salaryMinBalance: e.target.value }))} /></Field>
          <Field label="Max single deposit"><input type="number" min="1" step="0.01" required value={form.maxDepositAmount} onChange={(e) => setForm((p) => ({ ...p, maxDepositAmount: e.target.value }))} /></Field>
          <Field label="Max single withdrawal"><input type="number" min="1" step="0.01" required value={form.maxWithdrawalAmount} onChange={(e) => setForm((p) => ({ ...p, maxWithdrawalAmount: e.target.value }))} /></Field>
          <Field label="Max single transfer"><input type="number" min="1" step="0.01" required value={form.maxTransferAmount} onChange={(e) => setForm((p) => ({ ...p, maxTransferAmount: e.target.value }))} /></Field>
          <Field label="Daily withdrawal limit"><input type="number" min="1" step="0.01" required value={form.dailyWithdrawalLimit} onChange={(e) => setForm((p) => ({ ...p, dailyWithdrawalLimit: e.target.value }))} /></Field>
          <Field label="Daily transfer limit"><input type="number" min="1" step="0.01" required value={form.dailyTransferLimit} onChange={(e) => setForm((p) => ({ ...p, dailyTransferLimit: e.target.value }))} /></Field>
        </div>
      </section>
    </form>
  )
}

function AdminNotificationsView({ notifications, onRead, onReadAll, onDelete }) {
  return (
    <div className="form-stack animate-in">
      <PageHeader
        eyebrow="Operational Alerts"
        title="Notifications"
        description="System notifications generated from account requests and status changes."
        actions={<button type="button" className="btn btn-secondary btn-sm" onClick={onReadAll}>Mark all read</button>}
      />
      <section className="panel">
        {notifications.items?.length ? (
          <div className="txn-list">
            {notifications.items.map((item) => (
              <div key={item.id} className={`notif-row${item.read ? '' : ' unread'}`} style={{ borderRadius: 10 }}>
                <button type="button" className="notif-row-main" onClick={() => onRead(item)}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                    <b>{item.title}</b>
                    <StatusBadge status={item.category} />
                  </div>
                  <p>{item.message}</p>
                  <small>{formatDateTime(item.createdAt)}</small>
                </button>
                <button type="button" className="icon-btn" aria-label="Delete notification" onClick={() => onDelete(item.id)}><Icon.Trash size={14} /></button>
              </div>
            ))}
          </div>
        ) : (
          <EmptyState icon={<Icon.Bell size={24} />} title="No alerts" description="You are all caught up." />
        )}
      </section>
    </div>
  )
}

function AdminSecurityView({ overview, events }) {
  return (
    <div className="form-stack animate-in">
      <PageHeader eyebrow="Risk & Access" title="Security Center" description="Monitor sign-in activity, throttling blocks, and password security events." />
      <section className="grid-3">
        <article className="stat-card"><span className="stat-label">Failed Logins (24h)</span><strong className="stat-value tabular">{countFormat(overview?.failedLoginsLast24Hours)}</strong></article>
        <article className="stat-card"><span className="stat-label">Active Users Today</span><strong className="stat-value tabular text-success">{countFormat(overview?.dailyActiveUsers)}</strong></article>
        <article className="stat-card"><span className="stat-label">Recent Events</span><strong className="stat-value tabular">{countFormat(events.length)}</strong></article>
      </section>
      <section className="panel">
        {events.length ? (
          <div className="table-wrap">
            <table className="data-table">
              <thead><tr><th>Event</th><th>Identity</th><th>Details</th><th>IP</th><th>Timestamp</th></tr></thead>
              <tbody>
                {events.map((e) => (
                  <tr key={e.id}>
                    <td><StatusBadge status={e.eventType} /></td>
                    <td>{e.email || (e.actorUserId ? `User #${e.actorUserId}` : 'System')}</td>
                    <td>{e.details || '—'}</td>
                    <td className="mono">{e.clientIp || '—'}</td>
                    <td>{formatDateTime(e.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <EmptyState icon={<Icon.Shield size={24} />} title="No security events" description="Sign-in and recovery events will be listed here." />
        )}
      </section>
    </div>
  )
}

function AdminAuditView({ initialEntries }) {
  const [entries, setEntries] = useState(initialEntries || [])
  const [query, setQuery] = useState('')
  const [action, setAction] = useState('')

  const search = async (e) => {
    e?.preventDefault()
    setEntries(await api.adminAuditLog(query, action))
  }

  return (
    <div className="form-stack animate-in">
      <PageHeader eyebrow="Compliance Trail" title="Audit Logs" description="Immutable history of every administrative change, approval, limit override, and ledger adjustment." />
      <section className="panel">
        <form className="filter-bar" onSubmit={search}>
          <input placeholder="Search actor, target, or details…" value={query} onChange={(e) => setQuery(e.target.value)} />
          <input placeholder="Action filter (e.g. LEDGER_ADJUSTMENT)" value={action} onChange={(e) => setAction(e.target.value)} />
          <button type="submit" className="btn btn-primary">Filter</button>
          <button type="button" className="btn btn-secondary" onClick={async () => { setQuery(''); setAction(''); setEntries(await api.adminAuditLog('', '')) }}>Clear</button>
        </form>
        {entries.length ? (
          <div className="table-wrap">
            <table className="data-table">
              <thead><tr><th>Action</th><th>Actor</th><th>Target</th><th>Details / Reason</th><th>Timestamp</th></tr></thead>
              <tbody>
                {entries.map((entry) => (
                  <tr key={entry.id}>
                    <td><StatusBadge status="INFO" label={entry.action} /></td>
                    <td><b>{entry.adminName || `Admin #${entry.adminUserId}`}</b><small>{entry.adminEmail || ''}</small></td>
                    <td>{entry.targetName ? <><b>{entry.targetName}</b><small>{entry.targetEmail || ''}</small></> : (entry.targetUserId ? `User #${entry.targetUserId}` : '—')}</td>
                    <td>{entry.details || '—'}</td>
                    <td>{formatDateTime(entry.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <EmptyState icon={<Icon.List size={24} />} title="No audit logs found" description="Try clearing the search filters." />
        )}
      </section>
    </div>
  )
}

function AdminProfileView({ user, busy, onUpdateProfile, onUploadPhoto, onDeletePhoto, onChangePassword }) {
  const [fullName, setFullName] = useState(user.fullName)
  const [mobile, setMobile] = useState(user.mobile)
  const [pwForm, setPwForm] = useState({ currentPassword: '', newPassword: '', confirmPassword: '' })
  const [pwMsg, setPwMsg] = useState('')
  const [pwErr, setPwErr] = useState('')

  const submitPw = async (e) => {
    e.preventDefault()
    setPwErr('')
    setPwMsg('')
    try {
      await onChangePassword(pwForm)
      setPwForm({ currentPassword: '', newPassword: '', confirmPassword: '' })
      setPwMsg('Administrator password updated.')
    } catch (err) {
      setPwErr(err.message)
    }
  }

  return (
    <div className="form-stack animate-in">
      <PageHeader eyebrow="Administrator Profile" title={firstName(user.fullName)} description="Manage your administrator profile and password." />
      <div className="profile-grid">
        <section className="panel profile-card">
          <Avatar user={user} size="lg" />
          <h3>{user.fullName}</h3>
          <p>{user.email}</p>
          <StatusBadge status="ACTIVE" label="ADMIN" />
          <label className="btn btn-secondary btn-sm file-upload-btn">
            {user.hasProfilePhoto ? 'Change photo' : 'Upload photo'}
            <input type="file" accept="image/jpeg,image/png" onChange={(e) => { const f = e.target.files?.[0]; if (f) onUploadPhoto(f); e.target.value = '' }} />
          </label>
          {user.hasProfilePhoto && <button type="button" className="link-btn" onClick={onDeletePhoto}>Remove photo</button>}
        </section>

        <div className="form-stack">
          <form className="panel form-stack" onSubmit={(e) => { e.preventDefault(); onUpdateProfile({ fullName: fullName.trim(), mobile: mobile.trim() }) }}>
            <div className="form-row-2">
              <Field label="Full name"><input required value={fullName} onChange={(e) => setFullName(e.target.value)} /></Field>
              <Field label="Mobile number"><input required pattern="[0-9]{10}" maxLength={10} value={mobile} onChange={(e) => setMobile(e.target.value)} /></Field>
            </div>
            <div><button type="submit" className="btn btn-primary" disabled={busy}>Save profile</button></div>
          </form>

          <form className="panel form-stack" onSubmit={submitPw}>
            <h3>Change Password</h3>
            {pwErr && <div className="alert alert-error">{pwErr}</div>}
            {pwMsg && <div className="alert alert-success">{pwMsg}</div>}
            <Field label="Current password"><input type="password" required value={pwForm.currentPassword} onChange={(e) => setPwForm((p) => ({ ...p, currentPassword: e.target.value }))} /></Field>
            <div className="form-row-2">
              <Field label="New password"><input type="password" required minLength={8} maxLength={64} value={pwForm.newPassword} onChange={(e) => setPwForm((p) => ({ ...p, newPassword: e.target.value }))} /></Field>
              <Field label="Confirm password"><input type="password" required minLength={8} maxLength={64} value={pwForm.confirmPassword} onChange={(e) => setPwForm((p) => ({ ...p, confirmPassword: e.target.value }))} /></Field>
            </div>
            <PasswordStrength password={pwForm.newPassword} />
            <div><button type="submit" className="btn btn-primary" disabled={busy}>Update password</button></div>
          </form>
        </div>
      </div>
    </div>
  )
}
