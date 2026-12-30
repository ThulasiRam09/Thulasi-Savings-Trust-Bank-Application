import { useEffect, useMemo, useState } from 'react'
import { api } from '../api.js'
import { CashFlowChart } from '../components/Charts.jsx'
import { BrandLogo, Icon } from '../components/Icons.jsx'
import { useSidebar } from '../utils/useSidebar.js'
import {
  AnimatedAmount,
  Avatar,
  EmptyState,
  Field,
  Modal,
  PageHeader,
  Pagination,
  PasswordStrength,
  ReceiptModal,
  StatusBadge,
  ThemeToggle,
  Toast,
} from '../components/UI.jsx'
import {
  accountStatusLabel,
  firstName,
  formatDate,
  formatDateTime,
  greetingForNow,
  initials,
  isCredit,
  makeIdempotencyKey,
  maskAccount,
  money,
  shortMask,
} from '../utils/format.js'

const CUSTOMER_NAV = [
  { key: 'Dashboard', label: 'Dashboard', icon: Icon.Home, section: 'Banking' },
  { key: 'My Accounts', label: 'My Accounts', icon: Icon.Wallet, section: 'Banking' },
  { key: 'Deposit', label: 'Deposit', icon: Icon.ArrowDownLeft, section: 'Payments' },
  { key: 'Withdraw', label: 'Withdraw', icon: Icon.ArrowUpRight, section: 'Payments' },
  { key: 'Transfer', label: 'Transfer', icon: Icon.Swap, section: 'Payments' },
  { key: 'Transactions', label: 'Transactions', icon: Icon.Activity, section: 'Payments' },
  { key: 'Beneficiaries', label: 'Beneficiaries', icon: Icon.Users, section: 'Payments' },
  { key: 'Notifications', label: 'Notifications', icon: Icon.Bell, section: 'Account' },
  { key: 'Profile', label: 'Profile & Security', icon: Icon.User, section: 'Account' },
  { key: 'Settings', label: 'Settings', icon: Icon.Settings, section: 'Account' },
]

export default function CustomerWorkspace({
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
  accounts,
  accountRequests,
  transactions,
  beneficiaries,
  notifications,
  preferences,
  onPreferenceChange,
  onRefresh,
  onDeposit,
  onWithdraw,
  onTransfer,
  onCreateAccountRequest,
  onCancelAccountRequest,
  onRequestAccountStatus,
  onSaveBeneficiary,
  onDeleteBeneficiary,
  onUpdateProfile,
  onUploadPhoto,
  onDeletePhoto,
  onChangePassword,
  onReadNotification,
  onReadAllNotifications,
  onDeleteNotification,
}) {
  const { collapsed, width, dragging, mobileOpen, setMobileOpen, toggleDesktop, startResize } = useSidebar()
  const [notifOpen, setNotifOpen] = useState(false)
  const [balancesHidden, setBalancesHidden] = useState(false)
  const [receipt, setReceipt] = useState(null)
  const [receiptError, setReceiptError] = useState('')

  const bankName = bankSettings?.bankName || 'Thulasi Savings & Trust Bank'
  const activeAccounts = accounts.filter((a) => a.status === 'ACTIVE')
  const totalBalance = activeAccounts.reduce((sum, a) => sum + Number(a.balance || 0), 0)
  const sections = ['Banking', 'Payments', 'Account']

  const nav = (nextPage) => {
    setMobileOpen(false)
    setNotifOpen(false)
    onNavigate(nextPage)
  }

  const openReceipt = async (transactionId) => {
    if (!transactionId) return
    setReceiptError('')
    try {
      setReceipt(await api.transactionReceipt(transactionId))
    } catch (err) {
      setReceiptError(err.message || 'Could not load receipt.')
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
          onClick={() => nav('Dashboard')}
          aria-label={`${bankName} home`}
        >
          <BrandLogo compact={collapsed} name={bankName} subtitle="Personal Banking" />
        </button>

        <nav className="sidebar-nav" aria-label="Customer navigation">
          {sections.map((section) => (
            <div key={section} className="nav-group">
              <div className="nav-section-label">{section}</div>
              {CUSTOMER_NAV.filter((item) => item.section === section).map((item) => {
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
              <small>{user.status}</small>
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
            <button
              type="button"
              className="icon-btn menu-toggle"
              aria-label="Open navigation"
              onClick={() => setMobileOpen(true)}
            >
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
            <h1>{page}</h1>
          </div>

          <div className="topbar-right">
            <ThemeToggle theme={theme} onToggle={onToggleTheme} compact />
            <div className="notif-wrap">
              <button
                type="button"
                className="icon-btn"
                aria-label="Open notifications"
                aria-expanded={notifOpen}
                onClick={() => setNotifOpen((v) => !v)}
              >
                <Icon.Bell size={18} />
                {notifications.unreadCount > 0 && (
                  <span className="notif-count">{notifications.unreadCount > 99 ? '99+' : notifications.unreadCount}</span>
                )}
              </button>
              {notifOpen && (
                <div className="notif-popover" role="dialog" aria-label="Customer notifications">
                  <div className="notif-head">
                    <strong>Notifications</strong>
                    <button type="button" className="link-btn" onClick={onReadAllNotifications}>
                      Mark all read
                    </button>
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
                      <EmptyState title="You're all caught up" description="New alerts for deposits, transfers, and requests appear here." />
                    )}
                  </div>
                </div>
              )}
            </div>
            <button type="button" className="btn btn-secondary btn-sm" onClick={() => nav('Profile')}>
              <Avatar user={user} size="sm" />
              <span>{firstName(user.fullName)}</span>
            </button>
          </div>
        </header>

        <main className="shell-content">
          {bankSettings?.operationalNotice && (
            <div className="notice-banner" role="status">
              <Icon.AlertTriangle size={16} />
              <span>{bankSettings.operationalNotice}</span>
            </div>
          )}

          {(appError || receiptError) && (
            <div className="alert alert-error" role="alert">
              <span>{appError || receiptError}</span>
              <button type="button" className="btn btn-ghost btn-sm" onClick={() => { onDismissError(); setReceiptError('') }}>
                Dismiss
              </button>
            </div>
          )}

          {page === 'Dashboard' && (
            <DashboardView
              user={user}
              accounts={accounts}
              activeAccounts={activeAccounts}
              transactions={transactions}
              totalBalance={totalBalance}
              balancesHidden={balancesHidden}
              onToggleBalances={() => setBalancesHidden((v) => !v)}
              onNavigate={nav}
              onOpenReceipt={openReceipt}
              onRefresh={onRefresh}
              busy={busy}
            />
          )}

          {page === 'My Accounts' && (
            <AccountsView
              accounts={accounts}
              requests={accountRequests}
              userStatus={user.status}
              bankSettings={bankSettings}
              busy={busy}
              onCreateRequest={onCreateAccountRequest}
              onCancelRequest={onCancelAccountRequest}
              onStatusRequest={onRequestAccountStatus}
              onRefresh={onRefresh}
            />
          )}

          {page === 'Deposit' && (
            <MoneyFlowView
              type="DEPOSIT"
              accounts={activeAccounts}
              bankSettings={bankSettings}
              busy={busy}
              onSubmit={onDeposit}
              onViewReceipt={openReceipt}
            />
          )}

          {page === 'Withdraw' && (
            <MoneyFlowView
              type="WITHDRAW"
              accounts={activeAccounts}
              bankSettings={bankSettings}
              busy={busy}
              onSubmit={onWithdraw}
              onViewReceipt={openReceipt}
            />
          )}

          {page === 'Transfer' && (
            <TransferView
              accounts={activeAccounts}
              beneficiaries={beneficiaries}
              bankSettings={bankSettings}
              busy={busy}
              onTransfer={onTransfer}
              onViewReceipt={openReceipt}
            />
          )}

          {page === 'Transactions' && (
            <TransactionsView
              accounts={accounts}
              onOpenReceipt={openReceipt}
            />
          )}

          {page === 'Beneficiaries' && (
            <BeneficiariesView
              beneficiaries={beneficiaries}
              busy={busy}
              onSave={onSaveBeneficiary}
              onDelete={onDeleteBeneficiary}
            />
          )}

          {page === 'Notifications' && (
            <NotificationsView
              notifications={notifications}
              onRead={onReadNotification}
              onReadAll={onReadAllNotifications}
              onDelete={onDeleteNotification}
            />
          )}

          {page === 'Profile' && (
            <ProfileView
              user={user}
              accounts={accounts}
              busy={busy}
              onUpdateProfile={onUpdateProfile}
              onUploadPhoto={onUploadPhoto}
              onDeletePhoto={onDeletePhoto}
              onChangePassword={onChangePassword}
            />
          )}

          {page === 'Settings' && (
            <SettingsView
              theme={theme}
              onToggleTheme={onToggleTheme}
              preferences={preferences}
              onPreferenceChange={onPreferenceChange}
            />
          )}
        </main>

        <footer className="shell-footer">
          <span>{bankName} · Simulated Digital Banking Platform</span>
          <span>Decimal ledger · Idempotent API · Protected session</span>
        </footer>
      </div>

      <ReceiptModal receipt={receipt} onClose={() => setReceipt(null)} />
      <Toast toast={toast} onDismiss={onDismissToast} />
    </div>
  )
}

function DashboardView({
  user,
  accounts,
  activeAccounts,
  transactions,
  totalBalance,
  balancesHidden,
  onToggleBalances,
  onNavigate,
  onOpenReceipt,
  onRefresh,
  busy,
}) {
  const [revealed, setRevealed] = useState({})
  const toggleMask = (num) => setRevealed((prev) => ({ ...prev, [num]: !prev[num] }))

  const totals = useMemo(() => {
    const income = transactions.filter((t) => isCredit(t.transactionType))
      .reduce((s, t) => s + Number(t.amount || 0), 0)
    const expenses = transactions.filter((t) => !isCredit(t.transactionType))
      .reduce((s, t) => s + Number(t.amount || 0), 0)
    return { income, expenses, net: income - expenses }
  }, [transactions])

  const chartData = useMemo(() => {
    const now = new Date()
    return Array.from({ length: 6 }, (_, index) => {
      const m = new Date(now.getFullYear(), now.getMonth() - (5 - index), 1)
      const subset = transactions.filter((t) => {
        const d = new Date(t.transactionDate)
        return d.getFullYear() === m.getFullYear() && d.getMonth() === m.getMonth()
      })
      return {
        label: new Intl.DateTimeFormat('en-IN', { month: 'short' }).format(m),
        income: subset.filter((t) => isCredit(t.transactionType)).reduce((s, t) => s + Number(t.amount || 0), 0),
        expenses: subset.filter((t) => !isCredit(t.transactionType)).reduce((s, t) => s + Number(t.amount || 0), 0),
      }
    })
  }, [transactions])

  return (
    <div className="form-stack animate-in">
      <PageHeader
        eyebrow="Personal Overview"
        title={`${greetingForNow()}, ${firstName(user.fullName)}`}
        description="Here is your live account summary based on posted ledger entries."
        actions={(
          <button type="button" className="btn btn-secondary btn-sm" onClick={onRefresh} disabled={busy}>
            <Icon.Refresh size={14} /> Refresh
          </button>
        )}
      />

      {user.status === 'PENDING' && (
        <div className="alert alert-warning" role="status">
          <span>Your profile is currently pending administrator review. Once approved, you can open accounts and transact.</span>
        </div>
      )}

      <section className="hero-balance">
        <div>
          <div className="hero-balance-label">
            <span>Total Available Balance</span>
            <button
              type="button"
              className="hero-eye-btn"
              onClick={onToggleBalances}
              aria-label={balancesHidden ? 'Show balances' : 'Hide balances'}
            >
              {balancesHidden ? <Icon.Eye size={14} /> : <Icon.EyeOff size={14} />}
            </button>
          </div>
          <AnimatedAmount value={totalBalance} hidden={balancesHidden} className="hero-amount" />
          <span className="hero-sub">
            Across {activeAccounts.length} active {activeAccounts.length === 1 ? 'account' : 'accounts'}
            {accounts.length > activeAccounts.length ? ` (${accounts.length} total)` : ''}
          </span>
        </div>
        <div className="hero-actions">
          <button type="button" className="btn btn-primary" onClick={() => onNavigate('Transfer')}>
            <Icon.Swap size={16} /> Transfer
          </button>
          <button type="button" className="btn btn-secondary" onClick={() => onNavigate('Deposit')}>
            <Icon.ArrowDownLeft size={16} /> Deposit
          </button>
          <button type="button" className="btn btn-secondary" onClick={() => onNavigate('Withdraw')}>
            <Icon.ArrowUpRight size={16} /> Withdraw
          </button>
        </div>
      </section>

      <section className="quick-grid">
        <button type="button" className="quick-btn" onClick={() => onNavigate('Deposit')}>
          <span className="stat-icon success"><Icon.ArrowDownLeft size={18} /></span>
          <span><b>Deposit Funds</b><small>Credit an account</small></span>
        </button>
        <button type="button" className="quick-btn" onClick={() => onNavigate('Withdraw')}>
          <span className="stat-icon primary"><Icon.ArrowUpRight size={18} /></span>
          <span><b>Withdraw Funds</b><small>Debit with limit checks</small></span>
        </button>
        <button type="button" className="quick-btn" onClick={() => onNavigate('Transfer')}>
          <span className="stat-icon secondary"><Icon.Swap size={18} /></span>
          <span><b>Send Transfer</b><small>Internal bank transfer</small></span>
        </button>
        <button type="button" className="quick-btn" onClick={() => onNavigate('My Accounts')}>
          <span className="stat-icon warning"><Icon.Plus size={18} /></span>
          <span><b>Create Account</b><small>Savings, Current, Salary</small></span>
        </button>
      </section>

      <section className="grid-3">
        <article className="stat-card">
          <div className="stat-top">
            <span className="stat-label">Total Income</span>
            <span className="stat-icon success"><Icon.ArrowDownLeft size={16} /></span>
          </div>
          <strong className="stat-value tabular text-success">{balancesHidden ? '₹ ••••' : money(totals.income)}</strong>
          <small className="stat-note">Recorded credits & deposits</small>
        </article>
        <article className="stat-card">
          <div className="stat-top">
            <span className="stat-label">Total Expenses</span>
            <span className="stat-icon primary"><Icon.ArrowUpRight size={16} /></span>
          </div>
          <strong className="stat-value tabular">{balancesHidden ? '₹ ••••' : money(totals.expenses)}</strong>
          <small className="stat-note">Withdrawals & outgoing transfers</small>
        </article>
        <article className="stat-card">
          <div className="stat-top">
            <span className="stat-label">Net Cash Flow</span>
            <span className="stat-icon secondary"><Icon.BarChart size={16} /></span>
          </div>
          <strong className={`stat-value tabular ${totals.net >= 0 ? 'text-success' : 'text-danger'}`}>
            {balancesHidden ? '₹ ••••' : money(totals.net)}
          </strong>
          <small className="stat-note">Based on {transactions.length} ledger entries</small>
        </article>
      </section>

      <section className="panel">
        <div className="panel-head">
          <div>
            <span className="eyebrow">Accounts</span>
            <h3>Your Bank Accounts</h3>
          </div>
          <button type="button" className="link-btn" onClick={() => onNavigate('My Accounts')}>
            Manage all <Icon.ChevronRight size={14} />
          </button>
        </div>
        {accounts.length ? (
          <div className="grid-3">
            {accounts.slice(0, 6).map((account) => {
              const showNum = Boolean(revealed[account.accountNumber])
              const typeClass = `type-${String(account.accountType || 'savings').toLowerCase()}`
              return (
                <article key={account.accountNumber} className={`account-card ${typeClass}`}>
                  <div className="account-card-head">
                    <span className="account-type-pill">{account.accountType}</span>
                    <StatusBadge status={accountStatusLabel(account.status)} />
                  </div>
                  <div className="account-num-row">
                    <strong className="mono">{showNum ? account.accountNumber : maskAccount(account.accountNumber)}</strong>
                    <button
                      type="button"
                      className="icon-btn"
                      aria-label={showNum ? 'Mask account number' : 'Reveal account number'}
                      onClick={() => toggleMask(account.accountNumber)}
                    >
                      {showNum ? <Icon.EyeOff size={14} /> : <Icon.Eye size={14} />}
                    </button>
                  </div>
                  <div className="account-balance tabular">
                    {balancesHidden ? '₹ ••••••' : money(account.balance)}
                  </div>
                </article>
              )
            })}
          </div>
        ) : (
          <EmptyState
            icon={<Icon.Wallet size={22} />}
            title="No bank accounts yet"
            description="Open a Savings, Current, or Salary account to begin simulated deposits, withdrawals, and transfers."
            action={
              <button type="button" className="btn btn-primary btn-sm" onClick={() => onNavigate('My Accounts')}>
                <Icon.Plus size={14} /> Request an account
              </button>
            }
          />
        )}
      </section>

      <section className="grid-dashboard">
        <article className="panel">
          <div className="panel-head">
            <div>
              <span className="eyebrow">Cash Flow</span>
              <h3>Income vs Expenses</h3>
              <p>Last 6 months from recorded transactions</p>
            </div>
          </div>
          {transactions.length ? (
            <CashFlowChart data={chartData} />
          ) : (
            <EmptyState icon={<Icon.BarChart size={22} />} title="No activity to chart" description="Your monthly cash flow chart appears once transactions are recorded." />
          )}
        </article>

        <article className="panel">
          <div className="panel-head">
            <div>
              <span className="eyebrow">Recent Activity</span>
              <h3>Latest Transactions</h3>
            </div>
            <button type="button" className="link-btn" onClick={() => onNavigate('Transactions')}>
              View all <Icon.ChevronRight size={14} />
            </button>
          </div>
          {transactions.length ? (
            <div className="txn-list">
              {transactions.slice(0, 6).map((t) => {
                const credit = isCredit(t.transactionType)
                return (
                  <div className="txn-row" key={t.transactionId}>
                    <div className="txn-row-left">
                      <span className={`txn-icon ${credit ? 'credit' : 'debit'}`}>
                        {credit ? <Icon.ArrowDownLeft size={16} /> : <Icon.ArrowUpRight size={16} />}
                      </span>
                      <div className="txn-meta">
                        <b>{t.description || t.transactionType}</b>
                        <small>{shortMask(t.accountNumber)} · {formatDate(t.transactionDate)}</small>
                      </div>
                    </div>
                    <div className="txn-row-right">
                      <strong className={`txn-amount tabular ${credit ? 'text-success' : ''}`}>
                        {credit ? '+' : '−'}{money(t.amount)}
                      </strong>
                      <button type="button" className="icon-btn" title="View receipt" aria-label={`View receipt ${t.transactionId}`} onClick={() => onOpenReceipt(t.transactionId)}>
                        <Icon.FileText size={14} />
                      </button>
                    </div>
                  </div>
                )
              })}
            </div>
          ) : (
            <EmptyState icon={<Icon.Activity size={22} />} title="No transactions yet" description="Deposits, withdrawals, and transfers will appear here immediately." />
          )}
        </article>
      </section>
    </div>
  )
}

function AccountsView({
  accounts,
  requests,
  userStatus,
  bankSettings,
  busy,
  onCreateRequest,
  onCancelRequest,
  onStatusRequest,
  onRefresh,
}) {
  const supportedTypes = bankSettings?.supportedAccountTypes?.length
    ? bankSettings.supportedAccountTypes
    : ['SAVINGS', 'CURRENT', 'SALARY']
  const [modalOpen, setModalOpen] = useState(false)
  const [accountType, setAccountType] = useState(supportedTypes[0])
  const [reason, setReason] = useState('')
  const [error, setError] = useState('')
  const [revealed, setRevealed] = useState({})
  const pendingRequests = requests.filter((r) => r.status === 'PENDING')

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    try {
      await onCreateRequest({ accountType, reason: reason.trim() })
      setReason('')
      setModalOpen(false)
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <div className="form-stack animate-in">
      <PageHeader
        eyebrow="Account Portfolio"
        title="My Accounts"
        description="Manage multiple Savings, Current, and Salary accounts and view configured limits."
        actions={(
          <>
            <button type="button" className="btn btn-secondary btn-sm" onClick={onRefresh} disabled={busy}>
              <Icon.Refresh size={14} /> Refresh
            </button>
            {userStatus === 'ACTIVE' && (
              <button type="button" className="btn btn-primary btn-sm" onClick={() => { setError(''); setAccountType(supportedTypes[0]); setModalOpen(true) }}>
                <Icon.Plus size={14} /> Open New Account
              </button>
            )}
          </>
        )}
      />

      {accounts.length ? (
        <div className="grid-3">
          {accounts.map((account) => {
            const show = Boolean(revealed[account.accountNumber])
            const statusPending = pendingRequests.some((r) =>
              r.requestType === 'STATUS_CHANGE' && r.accountNumber === account.accountNumber)
            const desiredStatus = account.status === 'ACTIVE' ? 'FROZEN' : 'ACTIVE'
            return (
              <article key={account.accountNumber} className={`account-card type-${String(account.accountType || 'savings').toLowerCase()}`}>
                <div className="account-card-head">
                  <span className="account-type-pill">{account.accountType} Account</span>
                  <StatusBadge status={accountStatusLabel(account.status)} />
                </div>
                <div className="account-num-row">
                  <strong className="mono">{show ? account.accountNumber : maskAccount(account.accountNumber)}</strong>
                  <button type="button" className="icon-btn" onClick={() => setRevealed((p) => ({ ...p, [account.accountNumber]: !p[account.accountNumber] }))} aria-label={show ? 'Mask number' : 'Reveal number'}>
                    {show ? <Icon.EyeOff size={14} /> : <Icon.Eye size={14} />}
                  </button>
                </div>
                <div className="account-balance tabular">{money(account.balance)}</div>
                <div className="account-meta-grid">
                  <div><span>Min Balance</span><b className="tabular">{money(account.minimumBalance || 0)}</b></div>
                  <div><span>Opened</span><b>{formatDate(account.openedAt)}</b></div>
                  <div><span>Daily Withdraw</span><b className="tabular">{money(account.dailyWithdrawalLimit || 0)}</b></div>
                  <div><span>Daily Transfer</span><b className="tabular">{money(account.dailyTransferLimit || 0)}</b></div>
                </div>
                {account.status !== 'CLOSED' && (
                  <div className="account-card-actions">
                    <button
                      type="button"
                      className="btn btn-secondary btn-sm btn-block"
                      disabled={busy || statusPending}
                      onClick={() => onStatusRequest(account.accountNumber, desiredStatus)}
                    >
                      {statusPending ? 'Status request pending' : `Request ${desiredStatus === 'ACTIVE' ? 'activation' : 'freeze'}`}
                    </button>
                  </div>
                )}
              </article>
            )
          })}
        </div>
      ) : (
        <EmptyState
          icon={<Icon.Wallet size={24} />}
          title={userStatus === 'PENDING' ? 'Profile awaiting review' : 'No accounts linked yet'}
          description={userStatus === 'PENDING'
            ? 'An administrator will review and activate your customer profile before accounts can be opened.'
            : 'Click "Open New Account" to create a Savings, Current, or Salary account.'}
        />
      )}

      {requests.length > 0 && (
        <section className="panel">
          <div className="panel-head">
            <div><span className="eyebrow">Request History</span><h3>Account Applications & Status Changes</h3></div>
          </div>
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr><th>Request</th><th>Submitted</th><th>Account</th><th>Status</th><th>Review Note</th><th /></tr>
              </thead>
              <tbody>
                {requests.map((req) => (
                  <tr key={req.id}>
                    <td>
                      <b>{req.requestType === 'OPEN_ACCOUNT' ? `New ${req.accountType}` : `Set ${req.requestedStatus}`}</b>
                      {req.reason && <small>{req.reason}</small>}
                    </td>
                    <td>{formatDate(req.createdAt)}</td>
                    <td className="mono">{req.accountNumber || '—'}</td>
                    <td><StatusBadge status={req.status} /></td>
                    <td>{req.reviewNote || '—'}</td>
                    <td className="align-right">
                      {req.status === 'PENDING' && (
                        <button type="button" className="btn btn-danger btn-sm" disabled={busy} onClick={() => onCancelRequest(req.id)}>
                          Cancel
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      )}

      {modalOpen && (
        <Modal title="Open Another Account" eyebrow="New Application" onClose={() => setModalOpen(false)} size="sm">
          {error && <div className="alert alert-error" role="alert">{error}</div>}
          <p className="page-desc" style={{ margin: 0 }}>
            {bankSettings?.requireAdminApprovalForAccounts === false
              ? 'Self-service account opening is enabled. Your new account will open immediately with a ₹0.00 balance.'
              : 'Your request will be sent to an administrator for review and optional opening deposit verification.'}
          </p>
          <form className="form-stack" onSubmit={submit}>
            <Field label="Account type">
              <select value={accountType} onChange={(e) => setAccountType(e.target.value)}>
                {supportedTypes.map((type) => (
                  <option key={type} value={type}>
                    {type.charAt(0) + type.slice(1).toLowerCase()} Account
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Purpose / note (optional)">
              <input maxLength={255} placeholder="e.g. Monthly salary or emergency savings" value={reason} onChange={(e) => setReason(e.target.value)} />
            </Field>
            <div className="modal-actions">
              <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)}>Cancel</button>
              <button type="submit" className="btn btn-primary" disabled={busy}>
                {busy ? 'Submitting…' : 'Submit request'}
              </button>
            </div>
          </form>
        </Modal>
      )}
    </div>
  )
}

function MoneyFlowView({ type, accounts, bankSettings, busy, onSubmit, onViewReceipt }) {
  const isWithdraw = type === 'WITHDRAW'
  const maxAmount = Number(isWithdraw ? bankSettings?.maxWithdrawalAmount : bankSettings?.maxDepositAmount) || 99999.99
  const [accountNumber, setAccountNumber] = useState(accounts[0]?.accountNumber || '')
  const [amount, setAmount] = useState('')
  const [remarks, setRemarks] = useState('')
  const [error, setError] = useState('')
  const [confirmOpen, setConfirmOpen] = useState(false)
  const [idempotencyKey, setIdempotencyKey] = useState('')
  const [lastTxnId, setLastTxnId] = useState('')

  const selected = accounts.find((a) => a.accountNumber === accountNumber) || accounts[0]
  const value = Number(amount)
  const validPrecision = /^\d+(?:\.\d{1,2})?$/.test(amount)
  const minBalance = Number(selected?.minimumBalance || 0)
  const withinBalance = !isWithdraw || (value <= Number(selected?.balance || 0) && (Number(selected?.balance || 0) - value) >= minBalance)
  const canProceed = Boolean(selected && validPrecision && value >= 0.01 && value <= maxAmount && withinBalance && !busy)

  const confirm = async () => {
    const key = idempotencyKey || makeIdempotencyKey()
    setIdempotencyKey(key)
    setError('')
    try {
      const updated = await onSubmit(
        { accountNumber: selected.accountNumber, amount: value, remarks: remarks.trim() || undefined },
        key,
      )
      setConfirmOpen(false)
      setAmount('')
      setRemarks('')
      setIdempotencyKey('')
      if (updated?.lastTransactionId) {
        setLastTxnId(updated.lastTransactionId)
        onViewReceipt(updated.lastTransactionId)
      }
    } catch (err) {
      setError(err.message)
      setConfirmOpen(false)
    }
  }

  return (
    <div className="form-stack animate-in">
      <PageHeader
        eyebrow={isWithdraw ? 'Debit Transaction' : 'Credit Transaction'}
        title={isWithdraw ? 'Withdraw Funds' : 'Deposit Funds'}
        description={isWithdraw
          ? 'Simulated withdrawal with balance, minimum balance, and daily limit protection.'
          : 'Simulated deposit credited atomically with an idempotency key and receipt.'}
      />

      {!accounts.length ? (
        <div className="panel">
          <EmptyState icon={<Icon.Wallet size={24} />} title="Active account required" description="You need at least one active bank account before making transactions." />
        </div>
      ) : (
        <div className="grid-dashboard">
          <form className="panel form-stack" onSubmit={(e) => { e.preventDefault(); setError(''); setConfirmOpen(true) }}>
            {error && <div className="alert alert-error" role="alert">{error}</div>}
            {lastTxnId && (
              <div className="alert alert-success">
                <span>Transaction completed · Ref <strong className="mono">{lastTxnId}</strong></span>
                <button type="button" className="btn btn-secondary btn-sm" onClick={() => onViewReceipt(lastTxnId)}>View receipt</button>
              </div>
            )}
            <Field label={isWithdraw ? 'Account to debit' : 'Account to credit'}>
              <select
                value={selected.accountNumber}
                onChange={(e) => { setAccountNumber(e.target.value); setIdempotencyKey('') }}
              >
                {accounts.map((a) => (
                  <option key={a.accountNumber} value={a.accountNumber}>
                    {a.accountType} · {a.accountNumber} ({money(a.balance)})
                  </option>
                ))}
              </select>
            </Field>
            <div className="balance-callout">
              <span>Available balance</span>
              <strong className="tabular">{money(selected.balance)}</strong>
            </div>
            <Field
              label="Amount (INR)"
              hint={`Limit: ₹0.01 – ${money(maxAmount)}${isWithdraw ? ` · Min balance: ${money(minBalance)}` : ''}`}
              error={
                amount && !validPrecision
                  ? 'Use at most two decimal places.'
                  : amount && value > maxAmount
                    ? `Maximum single ${isWithdraw ? 'withdrawal' : 'deposit'} is ${money(maxAmount)}.`
                    : isWithdraw && validPrecision && value > Number(selected.balance || 0)
                      ? 'Insufficient balance for this withdrawal.'
                      : isWithdraw && validPrecision && (Number(selected.balance || 0) - value) < minBalance
                        ? `Minimum balance of ${money(minBalance)} must remain in this account.`
                        : ''
              }
            >
              <input
                type="number"
                required
                min="0.01"
                max={maxAmount}
                step="0.01"
                inputMode="decimal"
                placeholder="0.00"
                value={amount}
                onChange={(e) => { setAmount(e.target.value); setIdempotencyKey('') }}
              />
            </Field>
            <Field label="Remarks (optional)">
              <input maxLength={200} placeholder={isWithdraw ? 'e.g. ATM simulation' : 'e.g. Salary deposit'} value={remarks} onChange={(e) => setRemarks(e.target.value)} />
            </Field>
            <button type="submit" className="btn btn-primary" disabled={!canProceed}>
              Review {isWithdraw ? 'withdrawal' : 'deposit'}
            </button>
          </form>

          <aside className="panel form-stack">
            <div>
              <span className="eyebrow">Transaction Safeguards</span>
              <h3 style={{ margin: '4px 0 0' }}>Before you confirm</h3>
            </div>
            <dl className="detail-list">
              <div><dt>Account Type</dt><dd>{selected.accountType}</dd></div>
              <div><dt>Single Limit</dt><dd className="tabular">{money(maxAmount)}</dd></div>
              {isWithdraw && <div><dt>Daily Withdrawal Limit</dt><dd className="tabular">{money(selected.dailyWithdrawalLimit || 0)}</dd></div>}
              {isWithdraw && <div><dt>Required Min Balance</dt><dd className="tabular">{money(minBalance)}</dd></div>}
              <div><dt>Protection</dt><dd>Idempotent + Atomic</dd></div>
            </dl>
            <p className="sim-note">
              <Icon.Shield size={14} />
              <span>This is a simulated banking transaction. Every entry posts directly to the append-only ledger.</span>
            </p>
          </aside>
        </div>
      )}

      {confirmOpen && (
        <Modal title={`Confirm ${isWithdraw ? 'withdrawal' : 'deposit'}`} eyebrow="Review Details" onClose={() => setConfirmOpen(false)} size="sm">
          <dl className="detail-list">
            <div><dt>Account</dt><dd className="mono">{maskAccount(selected.accountNumber)}</dd></div>
            <div><dt>Current Balance</dt><dd className="tabular">{money(selected.balance)}</dd></div>
            <div><dt>Amount</dt><dd className="tabular">{money(value)}</dd></div>
            <div><dt>Projected Balance</dt><dd className="tabular">{money(isWithdraw ? Number(selected.balance) - value : Number(selected.balance) + value)}</dd></div>
          </dl>
          <div className="modal-actions">
            <button type="button" className="btn btn-secondary" onClick={() => setConfirmOpen(false)} disabled={busy}>Go back</button>
            <button type="button" className="btn btn-primary" onClick={confirm} disabled={busy}>
              {busy ? 'Processing…' : `Confirm ${isWithdraw ? 'withdrawal' : 'deposit'}`}
            </button>
          </div>
        </Modal>
      )}
    </div>
  )
}

function TransferView({ accounts, beneficiaries, bankSettings, busy, onTransfer, onViewReceipt }) {
  const maxTransfer = Number(bankSettings?.maxTransferAmount) || 99999.99
  const [fromAccount, setFromAccount] = useState(accounts[0]?.accountNumber || '')
  const [toAccount, setToAccount] = useState('')
  const [amount, setAmount] = useState('')
  const [remarks, setRemarks] = useState('')
  const [recipient, setRecipient] = useState(null)
  const [lookupBusy, setLookupBusy] = useState(false)
  const [lookupError, setLookupError] = useState('')
  const [error, setError] = useState('')
  const [confirmOpen, setConfirmOpen] = useState(false)
  const [idempotencyKey, setIdempotencyKey] = useState('')
  const [lastRef, setLastRef] = useState('')

  const sender = accounts.find((a) => a.accountNumber === fromAccount) || accounts[0]
  const value = Number(amount)
  const validAmount = /^\d+(?:\.\d{1,2})?$/.test(amount) && value >= 0.01 && value <= maxTransfer
  const minBalance = Number(sender?.minimumBalance || 0)
  const sameAccount = toAccount.trim() && sender && toAccount.trim() === sender.accountNumber
  const withinFunds = sender && value <= Number(sender.balance || 0) && (Number(sender.balance || 0) - value) >= minBalance
  const canReview = Boolean(sender && toAccount.trim() && !sameAccount && validAmount && withinFunds && !busy)

  const verifyRecipient = async (accountNum = toAccount) => {
    const cleaned = accountNum.trim()
    if (!cleaned) return
    setLookupBusy(true)
    setLookupError('')
    setRecipient(null)
    try {
      const info = await api.lookupRecipient(cleaned)
      setRecipient(info)
    } catch (err) {
      setLookupError(err.message)
    } finally {
      setLookupBusy(false)
    }
  }

  const confirm = async () => {
    const key = idempotencyKey || makeIdempotencyKey()
    setIdempotencyKey(key)
    setError('')
    try {
      const result = await onTransfer(
        {
          fromAccountNumber: sender.accountNumber,
          toAccountNumber: toAccount.trim(),
          amount: value,
          remarks: remarks.trim(),
        },
        key,
      )
      setConfirmOpen(false)
      setToAccount('')
      setAmount('')
      setRemarks('')
      setRecipient(null)
      setIdempotencyKey('')
      const txnId = result?.[0]?.transactionId
      if (txnId) {
        setLastRef(txnId)
        onViewReceipt(txnId)
      }
    } catch (err) {
      setError(err.message)
      setConfirmOpen(false)
    }
  }

  if (!accounts.length) {
    return (
      <div className="panel animate-in">
        <EmptyState icon={<Icon.Swap size={24} />} title="Active account required" description="Internal transfers become available once you have an active account." />
      </div>
    )
  }

  const otherOwnAccounts = accounts.filter((a) => a.accountNumber !== sender.accountNumber)

  return (
    <div className="form-stack animate-in">
      <PageHeader
        eyebrow="Internal Fund Transfers"
        title="Transfer Money"
        description="Move funds atomically between your own accounts or to another registered Thulasi Savings & Trust Bank account."
      />

      <div className="grid-dashboard">
        <form className="panel form-stack" onSubmit={(e) => { e.preventDefault(); setError(''); setConfirmOpen(true) }}>
          {error && <div className="alert alert-error" role="alert">{error}</div>}
          {lastRef && (
            <div className="alert alert-success">
              <span>Transfer completed · Ref <strong className="mono">{lastRef}</strong></span>
              <button type="button" className="btn btn-secondary btn-sm" onClick={() => onViewReceipt(lastRef)}>Receipt</button>
            </div>
          )}

          <Field label="Source account">
            <select value={sender.accountNumber} onChange={(e) => { setFromAccount(e.target.value); setIdempotencyKey('') }}>
              {accounts.map((a) => (
                <option key={a.accountNumber} value={a.accountNumber}>
                  {a.accountType} · {a.accountNumber} ({money(a.balance)})
                </option>
              ))}
            </select>
          </Field>

          <div className="balance-callout">
            <span>Available balance</span>
            <strong className="tabular">{money(sender.balance)}</strong>
          </div>

          {(beneficiaries.length > 0 || otherOwnAccounts.length > 0) && (
            <div className="form-row-2">
              {otherOwnAccounts.length > 0 && (
                <Field label="Quick pick: your accounts">
                  <select value="" onChange={(e) => { if (e.target.value) { setToAccount(e.target.value); setIdempotencyKey(''); verifyRecipient(e.target.value) } }}>
                    <option value="">Choose own account</option>
                    {otherOwnAccounts.map((a) => (
                      <option key={a.accountNumber} value={a.accountNumber}>
                        {a.accountType} · {a.accountNumber}
                      </option>
                    ))}
                  </select>
                </Field>
              )}
              {beneficiaries.length > 0 && (
                <Field label="Saved beneficiary">
                  <select value="" onChange={(e) => { if (e.target.value) { setToAccount(e.target.value); setIdempotencyKey(''); verifyRecipient(e.target.value) } }}>
                    <option value="">Choose recipient</option>
                    {beneficiaries.map((b) => (
                      <option key={b.id} value={b.accountNumber}>
                        {b.name} · {b.accountNumber}
                      </option>
                    ))}
                  </select>
                </Field>
              )}
            </div>
          )}

          <Field label="Recipient account number" error={sameAccount ? 'Source and destination accounts must be different.' : lookupError}>
            <div className="input-with-btn">
              <input
                type="text"
                required
                maxLength={20}
                placeholder="NVB12345678"
                value={toAccount}
                onChange={(e) => { setToAccount(e.target.value); setRecipient(null); setLookupError(''); setIdempotencyKey('') }}
              />
              <button
                type="button"
                className="btn btn-secondary"
                disabled={!toAccount.trim() || lookupBusy}
                onClick={() => verifyRecipient()}
              >
                {lookupBusy ? 'Checking…' : 'Verify'}
              </button>
            </div>
          </Field>

          {recipient && (
            <div className="recipient-card" role="status">
              <div>
                <b>{recipient.maskedHolderName}</b>
                <small className="mono">{recipient.accountType} · {recipient.maskedAccountNumber}{recipient.ownAccount ? ' (Your account)' : ''}</small>
              </div>
              <StatusBadge status="ACTIVE" label="Verified" />
            </div>
          )}

          <Field
            label="Amount (INR)"
            hint={`Limit: ₹0.01 – ${money(maxTransfer)} · Daily limit: ${money(sender.dailyTransferLimit || 0)}`}
            error={
              amount && !validAmount
                ? `Enter an amount between ₹0.01 and ${money(maxTransfer)} (max 2 decimals).`
                : validAmount && !withinFunds
                  ? `Insufficient funds or minimum balance of ${money(minBalance)} required.`
                  : ''
            }
          >
            <input
              type="number"
              required
              min="0.01"
              max={maxTransfer}
              step="0.01"
              inputMode="decimal"
              placeholder="0.00"
              value={amount}
              onChange={(e) => { setAmount(e.target.value); setIdempotencyKey('') }}
            />
          </Field>

          <Field label="Remarks (optional)">
            <input maxLength={200} placeholder="e.g. Monthly rent or savings transfer" value={remarks} onChange={(e) => setRemarks(e.target.value)} />
          </Field>

          <button type="submit" className="btn btn-primary" disabled={!canReview}>
            Review transfer
          </button>
        </form>

        <aside className="panel form-stack">
          <div>
            <span className="eyebrow">Transfer Protection</span>
            <h3 style={{ margin: '4px 0 0' }}>Server-side guarantees</h3>
          </div>
          <dl className="detail-list">
            <div><dt>Execution</dt><dd>Atomic debit & credit</dd></div>
            <div><dt>Concurrency</dt><dd>Pessimistic row locking</dd></div>
            <div><dt>Duplicate Guard</dt><dd>UUID idempotency key</dd></div>
            <div><dt>Daily Limit</dt><dd className="tabular">{money(sender.dailyTransferLimit || 0)}</dd></div>
          </dl>
          <p className="sim-note">
            <Icon.Shield size={14} />
            <span>Simulated internal transfer within Thulasi Savings & Trust Bank. Use Verify to preview the masked recipient identity before sending.</span>
          </p>
        </aside>
      </div>

      {confirmOpen && (
        <Modal title="Confirm Transfer" eyebrow="Final Review" onClose={() => setConfirmOpen(false)} size="sm">
          <dl className="detail-list">
            <div><dt>From</dt><dd className="mono">{sender.accountNumber}</dd></div>
            <div><dt>To</dt><dd className="mono">{toAccount.trim()}</dd></div>
            {recipient && <div><dt>Recipient</dt><dd>{recipient.maskedHolderName}</dd></div>}
            <div><dt>Amount</dt><dd className="tabular">{money(value)}</dd></div>
            {remarks.trim() && <div><dt>Remarks</dt><dd>{remarks.trim()}</dd></div>}
          </dl>
          <div className="modal-actions">
            <button type="button" className="btn btn-secondary" onClick={() => setConfirmOpen(false)} disabled={busy}>Go back</button>
            <button type="button" className="btn btn-primary" onClick={confirm} disabled={busy}>
              {busy ? 'Processing…' : 'Confirm transfer'}
            </button>
          </div>
        </Modal>
      )}
    </div>
  )
}

function TransactionsView({ accounts, onOpenReceipt }) {
  const [filters, setFilters] = useState({ query: '', type: 'ALL', accountNumber: '', fromDate: '', toDate: '' })
  const [page, setPage] = useState(0)
  const [viewMode, setViewMode] = useState('table')
  const [data, setData] = useState({ items: [], page: 0, size: 10, totalElements: 0, totalPages: 1, totalCredits: 0, totalDebits: 0 })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    const load = async () => {
      setLoading(true)
      setError('')
      try {
        const res = await api.searchTransactions({ ...filters, page, size: 10 })
        if (active) setData(res)
      } catch (err) {
        if (active) setError(err.message)
      } finally {
        if (active) setLoading(false)
      }
    }
    load()
    return () => { active = false }
  }, [filters, page])

  const updateFilter = (key, val) => {
    setPage(0)
    setFilters((prev) => ({ ...prev, [key]: val }))
  }

  return (
    <div className="form-stack animate-in">
      <PageHeader
        eyebrow="Ledger Statement"
        title="Transactions"
        description="Searchable, paginated transaction history with CSV export and downloadable receipts."
        actions={(
          <>
            <div className="pill-tabs">
              <button type="button" className={`pill-tab${viewMode === 'table' ? ' active' : ''}`} onClick={() => setViewMode('table')}>Table</button>
              <button type="button" className={`pill-tab${viewMode === 'timeline' ? ' active' : ''}`} onClick={() => setViewMode('timeline')}>Timeline</button>
            </div>
            <a className="btn btn-secondary btn-sm" href={api.exportTransactionsUrl(filters)}>
              <Icon.Download size={14} /> Export CSV
            </a>
          </>
        )}
      />

      <div className="grid-3">
        <article className="stat-card">
          <span className="stat-label">Matched Records</span>
          <strong className="stat-value tabular">{data.totalElements}</strong>
        </article>
        <article className="stat-card">
          <span className="stat-label">Credits (Filtered)</span>
          <strong className="stat-value tabular text-success">{money(data.totalCredits)}</strong>
        </article>
        <article className="stat-card">
          <span className="stat-label">Debits (Filtered)</span>
          <strong className="stat-value tabular">{money(data.totalDebits)}</strong>
        </article>
      </div>

      <section className="panel">
        <div className="filter-bar">
          <input
            aria-label="Search transactions"
            placeholder="Search reference or description…"
            value={filters.query}
            onChange={(e) => updateFilter('query', e.target.value)}
          />
          <select aria-label="Filter by account" value={filters.accountNumber} onChange={(e) => updateFilter('accountNumber', e.target.value)}>
            <option value="">All accounts</option>
            {accounts.map((a) => <option key={a.accountNumber} value={a.accountNumber}>{a.accountType} · {a.accountNumber}</option>)}
          </select>
          <select aria-label="Transaction type" value={filters.type} onChange={(e) => updateFilter('type', e.target.value)}>
            <option value="ALL">All types</option>
            <option value="DEPOSIT">Deposit</option>
            <option value="WITHDRAW">Withdraw</option>
            <option value="TRANSFER IN">Transfer In</option>
            <option value="TRANSFER OUT">Transfer Out</option>
            <option value="ACCOUNT OPEN">Account Open</option>
          </select>
          <Field label="From">
            <input type="date" aria-label="From date" value={filters.fromDate} onChange={(e) => updateFilter('fromDate', e.target.value)} />
          </Field>
          <Field label="To">
            <input type="date" aria-label="To date" value={filters.toDate} onChange={(e) => updateFilter('toDate', e.target.value)} />
          </Field>
        </div>

        {error && <div className="alert alert-error">{error}</div>}

        {loading ? (
          <EmptyState icon={<Icon.Clock size={22} />} title="Loading ledger…" description="Fetching paginated records from the server." />
        ) : !data.items.length ? (
          <EmptyState icon={<Icon.Activity size={22} />} title="No matching transactions" description="Try clearing your search or adjusting the date range." />
        ) : viewMode === 'table' ? (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr><th>Reference / Description</th><th>Account</th><th>Type</th><th>Date</th><th className="align-right">Amount</th><th className="align-right">Balance</th><th /></tr>
              </thead>
              <tbody>
                {data.items.map((item) => {
                  const credit = isCredit(item.transactionType)
                  return (
                    <tr key={item.transactionId} className="clickable" onClick={() => onOpenReceipt(item.transactionId)}>
                      <td>
                        <b>{item.description || item.transactionType}</b>
                        <small className="mono">{item.transactionId}</small>
                      </td>
                      <td className="mono">{item.accountNumber}</td>
                      <td><StatusBadge status={credit ? 'ACTIVE' : 'INFO'} label={item.transactionType} /></td>
                      <td>{formatDateTime(item.transactionDate)}</td>
                      <td className={`align-right tabular ${credit ? 'text-success' : ''}`}>
                        <strong>{credit ? '+' : '−'}{money(item.amount)}</strong>
                      </td>
                      <td className="align-right tabular">{money(item.balanceAfter)}</td>
                      <td className="align-right">
                        <button type="button" className="link-btn" onClick={(e) => { e.stopPropagation(); onOpenReceipt(item.transactionId) }}>
                          Receipt
                        </button>
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="timeline">
            {data.items.map((item) => {
              const credit = isCredit(item.transactionType)
              return (
                <div className="timeline-item" key={item.transactionId}>
                  <span className={`timeline-dot ${credit ? 'credit' : 'debit'}`} aria-hidden="true" />
                  <div>
                    <b>{item.description || item.transactionType}</b>
                    <small className="text-muted" style={{ display: 'block', marginTop: 3 }}>
                      <span className="mono">{item.transactionId}</span> · {formatDateTime(item.transactionDate)} · {shortMask(item.accountNumber)}
                    </small>
                  </div>
                  <div className="txn-row-right">
                    <strong className={`tabular ${credit ? 'text-success' : ''}`}>{credit ? '+' : '−'}{money(item.amount)}</strong>
                    <button type="button" className="btn btn-secondary btn-sm" onClick={() => onOpenReceipt(item.transactionId)}>Receipt</button>
                  </div>
                </div>
              )
            })}
          </div>
        )}

        <Pagination
          page={data.page}
          totalPages={data.totalPages}
          totalElements={data.totalElements}
          size={data.size}
          onPageChange={setPage}
        />
      </section>
    </div>
  )
}

function BeneficiariesView({ beneficiaries, busy, onSave, onDelete }) {
  const [modalOpen, setModalOpen] = useState(false)
  const [editing, setEditing] = useState(null)
  const [form, setForm] = useState({ name: '', accountNumber: '', bankName: 'Thulasi Savings & Trust Bank', ifscCode: 'TSTB0001001' })
  const [error, setError] = useState('')

  const openAdd = () => {
    setEditing(null)
    setForm({ name: '', accountNumber: '', bankName: 'Thulasi Savings & Trust Bank', ifscCode: 'TSTB0001001' })
    setError('')
    setModalOpen(true)
  }

  const openEdit = (b) => {
    setEditing(b)
    setForm({ name: b.name, accountNumber: b.accountNumber, bankName: b.bankName, ifscCode: b.ifscCode })
    setError('')
    setModalOpen(true)
  }

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    try {
      await onSave({ ...form, ifscCode: form.ifscCode.toUpperCase().trim() }, editing?.id)
      setModalOpen(false)
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <div className="form-stack animate-in">
      <PageHeader
        eyebrow="Saved Recipients"
        title="Beneficiaries"
        description="Save frequent transfer recipients for faster payments."
        actions={(
          <button type="button" className="btn btn-primary btn-sm" onClick={openAdd}>
            <Icon.Plus size={14} /> Add beneficiary
          </button>
        )}
      />

      {beneficiaries.length ? (
        <div className="form-stack">
          {beneficiaries.map((item) => (
            <article key={item.id} className="beneficiary-card">
              <div className="beneficiary-main">
                <span className="avatar avatar-md"><span className="avatar-initials">{initials(item.name)}</span></span>
                <div>
                  <b>{item.name}</b>
                  <small className="mono">{item.bankName} · {item.accountNumber} · IFSC {item.ifscCode}</small>
                </div>
              </div>
              <div className="row-actions">
                <button type="button" className="btn btn-secondary btn-sm" onClick={() => openEdit(item)}>Edit</button>
                <button type="button" className="btn btn-danger btn-sm" disabled={busy} onClick={() => onDelete(item.id)}>Remove</button>
              </div>
            </article>
          ))}
        </div>
      ) : (
        <div className="panel">
          <EmptyState icon={<Icon.Users size={24} />} title="No saved beneficiaries" description="Add a recipient to pre-fill internal transfers with one click." />
        </div>
      )}

      {modalOpen && (
        <Modal title={editing ? 'Edit beneficiary' : 'Add beneficiary'} eyebrow="Recipient Directory" onClose={() => setModalOpen(false)} size="sm">
          {error && <div className="alert alert-error">{error}</div>}
          <form className="form-stack" onSubmit={submit}>
            <Field label="Beneficiary name"><input required maxLength={100} value={form.name} onChange={(e) => setForm((p) => ({ ...p, name: e.target.value }))} /></Field>
            <Field label="Account number"><input required maxLength={20} value={form.accountNumber} onChange={(e) => setForm((p) => ({ ...p, accountNumber: e.target.value }))} /></Field>
            <Field label="Bank name"><input required maxLength={100} value={form.bankName} onChange={(e) => setForm((p) => ({ ...p, bankName: e.target.value }))} /></Field>
            <Field label="IFSC code"><input required pattern="[A-Z]{4}0[A-Z0-9]{6}" maxLength={11} value={form.ifscCode} onChange={(e) => setForm((p) => ({ ...p, ifscCode: e.target.value.toUpperCase() }))} /></Field>
            <div className="modal-actions">
              <button type="button" className="btn btn-secondary" onClick={() => setModalOpen(false)}>Cancel</button>
              <button type="submit" className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Save recipient'}</button>
            </div>
          </form>
        </Modal>
      )}
    </div>
  )
}

function NotificationsView({ notifications, onRead, onReadAll, onDelete }) {
  const [category, setCategory] = useState('ALL')
  const items = (notifications.items || []).filter((i) => category === 'ALL' || i.category === category)
  const categories = [...new Set((notifications.items || []).map((i) => i.category))]

  return (
    <div className="form-stack animate-in">
      <PageHeader
        eyebrow="In-App Alerts"
        title="Notifications"
        description="Real-time banking events for deposits, withdrawals, transfers, and security updates."
        actions={(
          <button type="button" className="btn btn-secondary btn-sm" onClick={onReadAll} disabled={!notifications.unreadCount}>
            Mark all read
          </button>
        )}
      />
      <section className="panel">
        <div className="pill-tabs" style={{ marginBottom: 14 }}>
          <button type="button" className={`pill-tab${category === 'ALL' ? ' active' : ''}`} onClick={() => setCategory('ALL')}>All</button>
          {categories.map((c) => (
            <button key={c} type="button" className={`pill-tab${category === c ? ' active' : ''}`} onClick={() => setCategory(c)}>
              {c.replaceAll('_', ' ')}
            </button>
          ))}
        </div>
        {items.length ? (
          <div className="txn-list">
            {items.map((item) => (
              <div key={item.id} className={`notif-row${item.read ? '' : ' unread'}`} style={{ borderRadius: 10 }}>
                <button type="button" className="notif-row-main" onClick={() => onRead(item)}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                    <b>{item.title}</b>
                    <StatusBadge status={item.category} />
                  </div>
                  <p>{item.message}</p>
                  <small>{formatDateTime(item.createdAt)}</small>
                </button>
                <button type="button" className="icon-btn" aria-label={`Delete ${item.title}`} onClick={() => onDelete(item.id)}>
                  <Icon.Trash size={14} />
                </button>
              </div>
            ))}
          </div>
        ) : (
          <EmptyState icon={<Icon.Bell size={24} />} title="No notifications" description="Nothing to show in this category." />
        )}
      </section>
    </div>
  )
}

function ProfileView({ user, accounts, busy, onUpdateProfile, onUploadPhoto, onDeletePhoto, onChangePassword }) {
  const [fullName, setFullName] = useState(user.fullName)
  const [mobile, setMobile] = useState(user.mobile)
  const [photoError, setPhotoError] = useState('')
  const [pwForm, setPwForm] = useState({ currentPassword: '', newPassword: '', confirmPassword: '' })
  const [pwError, setPwError] = useState('')
  const [pwSuccess, setPwSuccess] = useState('')
  const [showPw, setShowPw] = useState(false)

  const selectPhoto = (event) => {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (!file) return
    if (!['image/jpeg', 'image/png'].includes(file.type)) {
      setPhotoError('Choose a JPEG or PNG image.')
      return
    }
    if (file.size > 2 * 1024 * 1024) {
      setPhotoError('Choose an image that is 2 MB or smaller.')
      return
    }
    setPhotoError('')
    onUploadPhoto(file)
  }

  const submitPassword = async (event) => {
    event.preventDefault()
    setPwError('')
    setPwSuccess('')
    if (pwForm.newPassword !== pwForm.confirmPassword) {
      setPwError('New passwords do not match.')
      return
    }
    try {
      await onChangePassword(pwForm)
      setPwForm({ currentPassword: '', newPassword: '', confirmPassword: '' })
      setPwSuccess('Password updated successfully.')
    } catch (err) {
      setPwError(err.message)
    }
  }

  return (
    <div className="form-stack animate-in">
      <PageHeader
        eyebrow="Identity & Security"
        title="Profile & Security"
        description="Update your personal details, profile photo, and sign-in password."
      />

      <div className="profile-grid">
        <section className="panel profile-card">
          <Avatar user={user} size="lg" />
          <h3>{user.fullName}</h3>
          <p>{user.role === 'ADMIN' ? 'Administrator' : 'Customer'}</p>
          <StatusBadge status={user.status} />
          <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>Customer ID: <strong className="mono">{user.id}</strong></div>
          {photoError && <small className="field-error">{photoError}</small>}
          <label className="btn btn-secondary btn-sm file-upload-btn">
            {user.hasProfilePhoto ? 'Change photo' : 'Upload photo'}
            <input type="file" accept="image/jpeg,image/png" onChange={selectPhoto} disabled={busy} />
          </label>
          {user.hasProfilePhoto && (
            <button type="button" className="link-btn" onClick={onDeletePhoto} disabled={busy}>Remove photo</button>
          )}
          <small className="field-hint">JPEG or PNG, max 2 MB. Private to your session.</small>
        </section>

        <div className="form-stack">
          <form className="panel form-stack" onSubmit={(e) => { e.preventDefault(); onUpdateProfile({ fullName: fullName.trim(), mobile: mobile.trim() }) }}>
            <div><span className="eyebrow">Personal Details</span><h3 style={{ margin: '3px 0 0' }}>Account Profile</h3></div>
            <div className="form-row-2">
              <Field label="Full name"><input required maxLength={100} value={fullName} onChange={(e) => setFullName(e.target.value)} /></Field>
              <Field label="Mobile number"><input required pattern="[0-9]{10}" maxLength={10} inputMode="numeric" value={mobile} onChange={(e) => setMobile(e.target.value)} /></Field>
            </div>
            <div className="form-row-2">
              <Field label="Email address" hint="Sign-in identifier cannot be changed here."><input value={user.email} disabled /></Field>
              <Field label="Member since"><input value={formatDate(user.createdAt)} disabled /></Field>
            </div>
            <div>
              <button type="submit" className="btn btn-primary" disabled={busy}>Save profile</button>
            </div>
            {accounts?.length > 0 && (
              <div style={{ paddingTop: 8, borderTop: '1px solid var(--border)' }}>
                <span className="eyebrow">Linked Accounts</span>
                <div className="form-stack" style={{ marginTop: 8, gap: 6 }}>
                  {accounts.map((a) => (
                    <div key={a.accountNumber} className="balance-callout">
                      <span>{a.accountType} · <span className="mono">{maskAccount(a.accountNumber)}</span></span>
                      <StatusBadge status={accountStatusLabel(a.status)} />
                    </div>
                  ))}
                </div>
              </div>
            )}
          </form>

          <form className="panel form-stack" onSubmit={submitPassword}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <div><span className="eyebrow">Security</span><h3 style={{ margin: '3px 0 0' }}>Change Password</h3></div>
              <button type="button" className="btn btn-ghost btn-sm" onClick={() => setShowPw((v) => !v)}>
                {showPw ? <Icon.EyeOff size={15} /> : <Icon.Eye size={15} />} {showPw ? 'Hide' : 'Show'}
              </button>
            </div>
            {pwError && <div className="alert alert-error">{pwError}</div>}
            {pwSuccess && <div className="alert alert-success">{pwSuccess}</div>}
            <Field label="Current password">
              <input type={showPw ? 'text' : 'password'} required value={pwForm.currentPassword} onChange={(e) => setPwForm((p) => ({ ...p, currentPassword: e.target.value }))} />
            </Field>
            <div className="form-row-2">
              <Field label="New password">
                <input type={showPw ? 'text' : 'password'} required minLength={8} maxLength={64} value={pwForm.newPassword} onChange={(e) => setPwForm((p) => ({ ...p, newPassword: e.target.value }))} />
              </Field>
              <Field label="Confirm new password">
                <input type={showPw ? 'text' : 'password'} required minLength={8} maxLength={64} value={pwForm.confirmPassword} onChange={(e) => setPwForm((p) => ({ ...p, confirmPassword: e.target.value }))} />
              </Field>
            </div>
            <PasswordStrength password={pwForm.newPassword} />
            <div>
              <button type="submit" className="btn btn-primary" disabled={busy}>
                <Icon.Key size={15} /> Update password
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  )
}

function SettingsView({ theme, onToggleTheme, preferences, onPreferenceChange }) {
  const options = [
    ['transactionAlerts', 'Transaction alerts', 'Show preference reminders for deposits, withdrawals, and transfers.'],
    ['statementEmails', 'Monthly statements', 'Prefer monthly PDF/CSV statement delivery when SMTP is enabled.'],
    ['signInAlerts', 'Sign-in alerts', 'Keep sign-in notifications enabled for your profile.'],
  ]
  return (
    <div className="form-stack animate-in">
      <PageHeader
        eyebrow="Workspace Preferences"
        title="Settings"
        description="Customize appearance and local notification preferences."
      />
      <section className="panel">
        <div className="setting-row">
          <span>
            <b>Color theme</b>
            <small>Switch between Midnight Navy dark mode and high-clarity light mode. Saved in this browser.</small>
          </span>
          <ThemeToggle theme={theme} onToggle={onToggleTheme} />
        </div>
        {options.map(([key, title, desc]) => (
          <label className="setting-row" key={key}>
            <span><b>{title}</b><small>{desc}</small></span>
            <input type="checkbox" checked={Boolean(preferences[key])} onChange={(e) => onPreferenceChange(key, e.target.checked)} />
          </label>
        ))}
      </section>
    </div>
  )
}
