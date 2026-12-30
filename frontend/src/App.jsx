import { useEffect, useState } from 'react'
import { api } from './api.js'
import { BrandLogo } from './components/Icons.jsx'
import { Toast } from './components/UI.jsx'
import AdminWorkspace from './pages/AdminWorkspace.jsx'
import AuthPage from './pages/AuthPage.jsx'
import CustomerWorkspace from './pages/CustomerWorkspace.jsx'
import './styles.css'

const CUSTOMER_PAGES = ['Dashboard', 'My Accounts', 'Deposit', 'Withdraw', 'Transfer', 'Transactions', 'Beneficiaries', 'Notifications', 'Profile', 'Settings']
const ADMIN_PAGES = ['Overview', 'Account Requests', 'Customers', 'Accounts', 'Transactions', 'Bank Settings', 'Notifications', 'Security Center', 'Audit Logs', 'Profile', 'Settings']

const HASH_ALIASES = {
  'add-money': 'Deposit',
  'withdraw-money': 'Withdraw',
  'transfer-money': 'Transfer',
  'account-requests': 'Account Requests',
  'security-center': 'Security Center',
  'audit-logs': 'Audit Logs',
  'bank-settings': 'Bank Settings',
  'my-accounts': 'My Accounts',
}

function pageFromHash(isAdmin = false) {
  const raw = window.location.hash.slice(1).toLowerCase()
  if (HASH_ALIASES[raw]) return HASH_ALIASES[raw]
  const pool = isAdmin ? ADMIN_PAGES : CUSTOMER_PAGES
  return pool.find((item) => item.toLowerCase().replaceAll(' ', '-') === raw)
    || (isAdmin ? 'Overview' : 'Dashboard')
}

function readTheme() {
  try {
    return localStorage.getItem('tnb.theme') === 'light' ? 'light' : 'dark'
  } catch {
    return 'dark'
  }
}

function readPreferences(userId) {
  try {
    const stored = localStorage.getItem(`tnb.prefs.${userId}`)
    return stored ? JSON.parse(stored) : { transactionAlerts: true, statementEmails: true, signInAlerts: true }
  } catch {
    return { transactionAlerts: true, statementEmails: true, signInAlerts: true }
  }
}

function serviceErrorMessage(error) {
  const unavailable = error instanceof TypeError
    || error.status >= 500
    || /failed to fetch|networkerror|load failed|proxy/i.test(error.message || '')
  if (unavailable) {
    return 'The banking service is not responding. Make sure the Spring Boot backend and MySQL are running.'
  }
  return error.message || 'The banking service is unavailable.'
}

export default function App() {
  const [theme, setTheme] = useState(readTheme)
  const [user, setUser] = useState(null)
  const [booting, setBooting] = useState(true)
  const [page, setPage] = useState('Dashboard')
  const [authMode, setAuthMode] = useState('login')
  const [authError, setAuthError] = useState('')
  const [appError, setAppError] = useState('')
  const [toast, setToast] = useState(null)
  const [busy, setBusy] = useState(false)
  const [bankSettings, setBankSettings] = useState(null)

  const [accounts, setAccounts] = useState([])
  const [accountRequests, setAccountRequests] = useState([])
  const [transactions, setTransactions] = useState([])
  const [beneficiaries, setBeneficiaries] = useState([])
  const [customerNotifications, setCustomerNotifications] = useState({ unreadCount: 0, items: [] })

  const [adminOverview, setAdminOverview] = useState(null)
  const [adminUsers, setAdminUsers] = useState([])
  const [adminAccountRequests, setAdminAccountRequests] = useState([])
  const [selectedAdminUser, setSelectedAdminUser] = useState(null)
  const [legacyAccounts, setLegacyAccounts] = useState([])
  const [userQuery, setUserQuery] = useState('')
  const [userStatus, setUserStatus] = useState('')
  const [adminNotifications, setAdminNotifications] = useState({ unreadCount: 0, items: [] })
  const [adminSecurityEvents, setAdminSecurityEvents] = useState([])
  const [adminAuditEntries, setAdminAuditEntries] = useState([])
  const [preferences, setPreferences] = useState({})

  const notify = (message, tone = 'success') => setToast({ message, tone })

  useEffect(() => {
    document.documentElement.setAttribute('data-theme', theme)
    try {
      localStorage.setItem('tnb.theme', theme)
    } catch {
      // ignore storage quota errors
    }
  }, [theme])

  useEffect(() => {
    if (!toast) return undefined
    const timer = window.setTimeout(() => setToast(null), 4000)
    return () => window.clearTimeout(timer)
  }, [toast])

  useEffect(() => {
    if (user?.id) {
      try {
        localStorage.setItem(`tnb.prefs.${user.id}`, JSON.stringify(preferences))
      } catch {
        // ignore
      }
    }
  }, [preferences, user?.id])

  const navigate = (nextPage) => {
    setPage(nextPage)
    window.location.hash = nextPage.toLowerCase().replaceAll(' ', '-')
    setAppError('')
  }

  const loadCustomerData = async () => {
    const [accountRows, transactionRows, beneficiaryRows, accountRequestRows, notifData] = await Promise.all([
      api.accounts(),
      api.transactions(),
      api.beneficiaries(),
      api.accountRequests(),
      api.notifications(),
    ])
    setAccounts(accountRows)
    setTransactions(transactionRows)
    setBeneficiaries(beneficiaryRows)
    setAccountRequests(accountRequestRows)
    setCustomerNotifications(notifData)
  }

  const loadAdminData = async (query = userQuery, status = userStatus) => {
    const [overview, users, requestRows, notifications, securityEvents, auditEntries] = await Promise.all([
      api.adminOverview(),
      api.adminUsers(query, status),
      api.adminAccountRequests(),
      api.adminNotifications(),
      api.adminSecurityEvents(),
      api.adminAuditLog(),
    ])
    setAdminOverview(overview)
    setAdminUsers(users)
    setAdminAccountRequests(requestRows)
    setAdminNotifications(notifications)
    setAdminSecurityEvents(securityEvents)
    setAdminAuditEntries(auditEntries)
  }

  const loadUserData = async (session) => {
    setAppError('')
    if (session.role === 'ADMIN') await loadAdminData('', '')
    else await loadCustomerData()
  }

  useEffect(() => {
    let active = true
    const start = async () => {
      try {
        await api.csrf()
        const pub = await api.publicSettings().catch(() => null)
        if (active && pub) setBankSettings(pub)
        try {
          const session = await api.me()
          if (!active) return
          setUser(session)
          setPreferences(readPreferences(session.id))
          setPage(pageFromHash(session.role === 'ADMIN'))
          await loadUserData(session)
        } catch (error) {
          if (error.status !== 401) throw error
        }
      } catch (error) {
        if (active) setAppError(serviceErrorMessage(error))
      } finally {
        if (active) setBooting(false)
      }
    }
    start()
    return () => { active = false }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  useEffect(() => {
    if (!user) return undefined
    const onHash = () => setPage(pageFromHash(user.role === 'ADMIN'))
    window.addEventListener('hashchange', onHash)
    return () => window.removeEventListener('hashchange', onHash)
  }, [user])

  useEffect(() => {
    if (user?.role !== 'ADMIN') return undefined
    let active = true
    const timer = window.setInterval(async () => {
      try {
        const res = await api.adminNotifications()
        if (active) setAdminNotifications(res)
      } catch {
        // leave prior notifications intact
      }
    }, 20000)
    return () => { active = false; window.clearInterval(timer) }
  }, [user?.role])

  const handleLogin = async (credentials) => {
    setBusy(true)
    setAuthError('')
    try {
      const session = await api.login(credentials)
      setUser(session)
      setPreferences(readPreferences(session.id))
      navigate(session.role === 'ADMIN' ? 'Overview' : 'Dashboard')
      await loadUserData(session)
      notify(`Welcome back, ${session.fullName}`)
    } catch (error) {
      setAuthError(error.message)
    } finally {
      setBusy(false)
    }
  }

  const handleRegister = async (details) => {
    setBusy(true)
    setAuthError('')
    try {
      await api.register(details)
      setAuthMode('login')
      notify('Application received. An administrator will review it before access is enabled.')
    } catch (error) {
      setAuthError(error.message)
    } finally {
      setBusy(false)
    }
  }

  const handleLogout = async () => {
    setBusy(true)
    try {
      await api.logout()
    } catch (error) {
      if (error.status !== 401) setAppError(error.message)
    } finally {
      setUser(null)
      setAccounts([])
      setAccountRequests([])
      setTransactions([])
      setBeneficiaries([])
      setCustomerNotifications({ unreadCount: 0, items: [] })
      setAdminOverview(null)
      setAdminUsers([])
      setAdminAccountRequests([])
      setSelectedAdminUser(null)
      setAuthMode('login')
      setPage('Dashboard')
      window.location.hash = ''
      setBusy(false)
      notify('You have signed out.')
    }
  }

  const handleProfileSave = async (details) => {
    setBusy(true)
    try {
      setUser(await api.updateProfile(details))
      notify('Profile updated.')
    } catch (error) {
      setAppError(error.message)
    } finally {
      setBusy(false)
    }
  }

  const handlePhotoUpload = async (file) => {
    setBusy(true)
    try {
      setUser({ ...await api.uploadProfilePhoto(file), profilePhotoVersion: Date.now() })
      notify('Profile photo updated.')
    } catch (error) {
      setAppError(error.message)
    } finally {
      setBusy(false)
    }
  }

  const handlePhotoDelete = async () => {
    setBusy(true)
    try {
      await api.deleteProfilePhoto()
      setUser({ ...await api.me(), profilePhotoVersion: Date.now() })
      notify('Profile photo removed.')
    } catch (error) {
      setAppError(error.message)
    } finally {
      setBusy(false)
    }
  }

  const handleDeposit = async (details, key) => {
    setBusy(true)
    try {
      const updated = await api.deposit(details, key)
      await loadCustomerData()
      notify('Deposit completed.')
      return updated
    } catch (error) {
      setAppError(error.message)
      throw error
    } finally {
      setBusy(false)
    }
  }

  const handleWithdraw = async (details, key) => {
    setBusy(true)
    try {
      const updated = await api.withdraw(details, key)
      await loadCustomerData()
      notify('Withdrawal completed.')
      return updated
    } catch (error) {
      setAppError(error.message)
      throw error
    } finally {
      setBusy(false)
    }
  }

  const handleTransfer = async (details, key) => {
    setBusy(true)
    try {
      const result = await api.transfer(details, key)
      await loadCustomerData()
      notify('Transfer completed.')
      return result
    } catch (error) {
      setAppError(error.message)
      throw error
    } finally {
      setBusy(false)
    }
  }

  const handleAdminSelect = async (id) => {
    setBusy(true)
    try {
      const [details, unlinked] = await Promise.all([api.adminUser(id), api.adminLegacyAccounts()])
      setSelectedAdminUser(details)
      setLegacyAccounts(unlinked)
    } catch (error) {
      setAppError(error.message)
    } finally {
      setBusy(false)
    }
  }

  if (booting) {
    return (
      <main className="loading-screen">
        <div className="loading-box">
          <BrandLogo name={bankSettings?.bankName || 'Thulasi Savings & Trust Bank'} subtitle="Digital Banking" />
          <div className="spinner" aria-hidden="true" />
          <p>Connecting securely…</p>
        </div>
      </main>
    )
  }

  const toggleTheme = () => setTheme((prev) => (prev === 'dark' ? 'light' : 'dark'))

  if (!user) {
    return (
      <>
        <AuthPage
          mode={authMode}
          error={authError || appError}
          busy={busy}
          bankSettings={bankSettings}
          theme={theme}
          onToggleTheme={toggleTheme}
          onModeChange={(m) => { setAuthMode(m); setAuthError('') }}
          onLogin={handleLogin}
          onRegister={handleRegister}
          onForgotPassword={api.forgotPassword}
          onResetPassword={async (d) => {
            const res = await api.resetPassword(d)
            notify(res.message)
            return res
          }}
        />
        <Toast toast={toast} onDismiss={() => setToast(null)} />
      </>
    )
  }

  if (user.role === 'ADMIN') {
    const visiblePage = ADMIN_PAGES.includes(page) ? page : 'Overview'
    return (
      <AdminWorkspace
        user={user}
        page={visiblePage}
        onNavigate={navigate}
        onLogout={handleLogout}
        busy={busy}
        appError={appError}
        onDismissError={() => setAppError('')}
        toast={toast}
        onDismissToast={() => setToast(null)}
        theme={theme}
        onToggleTheme={toggleTheme}
        bankSettings={bankSettings}
        overview={adminOverview}
        users={adminUsers}
        userQuery={userQuery}
        userStatus={userStatus}
        selectedUser={selectedAdminUser}
        legacyAccounts={legacyAccounts}
        requests={adminAccountRequests}
        notifications={adminNotifications}
        securityEvents={adminSecurityEvents}
        auditEntries={adminAuditEntries}
        preferences={preferences}
        onPreferenceChange={(k, v) => setPreferences((p) => ({ ...p, [k]: v }))}
        onQueryChange={setUserQuery}
        onStatusChange={setUserStatus}
        onSearchUsers={async (q = userQuery, s = userStatus) => {
          setBusy(true)
          try {
            setUserQuery(q)
            setUserStatus(s)
            setAdminUsers(await api.adminUsers(q, s))
            setSelectedAdminUser(null)
          } catch (err) {
            setAppError(err.message)
          } finally {
            setBusy(false)
          }
        }}
        onSelectUser={handleAdminSelect}
        onUserStatus={async (id, nextStatus, reason) => {
          setBusy(true)
          try {
            await api.adminUpdateStatus(id, nextStatus, reason)
            await loadAdminData()
            await handleAdminSelect(id)
            notify(`User status changed to ${nextStatus.toLowerCase()}.`)
          } catch (err) {
            setAppError(err.message)
          } finally {
            setBusy(false)
          }
        }}
        onUpdateCustomer={async (id, details) => {
          setBusy(true)
          try {
            await api.adminUpdateCustomer(id, details)
            await loadAdminData()
            await handleAdminSelect(id)
            notify('Customer details updated.')
          } catch (err) {
            setAppError(err.message)
            throw err
          } finally {
            setBusy(false)
          }
        }}
        onOpenAccount={async (id, details) => {
          setBusy(true)
          try {
            await api.adminOpenAccount(id, details)
            await loadAdminData()
            await handleAdminSelect(id)
            notify('Account opened successfully.')
          } catch (err) {
            setAppError(err.message)
            throw err
          } finally {
            setBusy(false)
          }
        }}
        onLinkAccount={async (id, accountNumber) => {
          setBusy(true)
          try {
            await api.adminLinkAccount(id, accountNumber)
            await loadAdminData()
            await handleAdminSelect(id)
            notify('Legacy account linked.')
          } catch (err) {
            setAppError(err.message)
          } finally {
            setBusy(false)
          }
        }}
        onAccountStatus={async (account, nextStatus) => {
          setBusy(true)
          try {
            await api.adminSetAccountStatus(account.accountNumber, nextStatus)
            if (selectedAdminUser) await handleAdminSelect(selectedAdminUser.user.id)
            await loadAdminData()
            notify(`Account set to ${nextStatus.toLowerCase()}.`)
          } catch (err) {
            setAppError(err.message)
          } finally {
            setBusy(false)
          }
        }}
        onAccountClose={async (account) => {
          if (!window.confirm(`Close account ${account.accountNumber}? Historical records are retained.`)) return
          setBusy(true)
          try {
            await api.adminCloseAccount(account.accountNumber)
            if (selectedAdminUser) await handleAdminSelect(selectedAdminUser.user.id)
            await loadAdminData()
            notify('Account closed.')
          } catch (err) {
            setAppError(err.message)
          } finally {
            setBusy(false)
          }
        }}
        onReviewRequest={async (req, action, details) => {
          setBusy(true)
          try {
            if (action === 'approve') await api.adminApproveAccountRequest(req.id, details)
            else await api.adminRejectAccountRequest(req.id, details.reason)
            await loadAdminData()
            notify(action === 'approve' ? 'Request approved.' : 'Request rejected.')
          } catch (err) {
            setAppError(err.message)
            throw err
          } finally {
            setBusy(false)
          }
        }}
        onReadNotification={async (item) => {
          if (!item.read) await api.adminReadNotification(item.id)
          setAdminNotifications(await api.adminNotifications())
          if (item.requestId) navigate('Account Requests')
        }}
        onReadAllNotifications={async () => {
          await api.adminReadAllNotifications()
          setAdminNotifications(await api.adminNotifications())
        }}
        onDeleteNotification={async (id) => {
          await api.adminDeleteNotification(id)
          setAdminNotifications(await api.adminNotifications())
        }}
        onRefreshOverview={() => loadAdminData()}
        onSettingsUpdated={(updated) => setBankSettings(updated)}
        onUpdateProfile={handleProfileSave}
        onUploadPhoto={handlePhotoUpload}
        onDeletePhoto={handlePhotoDelete}
        onChangePassword={api.changePassword}
        onNotify={notify}
      />
    )
  }

  const visiblePage = CUSTOMER_PAGES.includes(page) ? page : 'Dashboard'
  return (
    <CustomerWorkspace
      user={user}
      page={visiblePage}
      onNavigate={navigate}
      onLogout={handleLogout}
      busy={busy}
      appError={appError}
      onDismissError={() => setAppError('')}
      toast={toast}
      onDismissToast={() => setToast(null)}
      theme={theme}
      onToggleTheme={toggleTheme}
      bankSettings={bankSettings}
      accounts={accounts}
      accountRequests={accountRequests}
      transactions={transactions}
      beneficiaries={beneficiaries}
      notifications={customerNotifications}
      preferences={preferences}
      onPreferenceChange={(k, v) => setPreferences((p) => ({ ...p, [k]: v }))}
      onRefresh={async () => { setBusy(true); try { await loadCustomerData(); notify('Refreshed.') } finally { setBusy(false) } }}
      onDeposit={handleDeposit}
      onWithdraw={handleWithdraw}
      onTransfer={handleTransfer}
      onCreateAccountRequest={async (details) => {
        setBusy(true)
        try {
          await api.createAccountRequest(details)
          await loadCustomerData()
          notify(bankSettings?.requireAdminApprovalForAccounts === false
            ? 'New account opened.'
            : 'Account request submitted for review.')
        } catch (err) {
          setAppError(err.message)
          throw err
        } finally {
          setBusy(false)
        }
      }}
      onCancelAccountRequest={async (id) => {
        if (!window.confirm('Cancel this pending account request?')) return
        setBusy(true)
        try {
          await api.cancelAccountRequest(id)
          setAccountRequests(await api.accountRequests())
          notify('Request cancelled.')
        } catch (err) {
          setAppError(err.message)
        } finally {
          setBusy(false)
        }
      }}
      onRequestAccountStatus={async (accountNumber, requestedStatus) => {
        setBusy(true)
        try {
          await api.requestAccountStatus(accountNumber, { requestedStatus })
          setAccountRequests(await api.accountRequests())
          notify('Status change request submitted.')
        } catch (err) {
          setAppError(err.message)
        } finally {
          setBusy(false)
        }
      }}
      onSaveBeneficiary={async (details, id) => {
        setBusy(true)
        try {
          if (id) await api.updateBeneficiary(id, details)
          else await api.addBeneficiary(details)
          setBeneficiaries(await api.beneficiaries())
          notify(id ? 'Beneficiary updated.' : 'Beneficiary added.')
        } catch (err) {
          setAppError(err.message)
          throw err
        } finally {
          setBusy(false)
        }
      }}
      onDeleteBeneficiary={async (id) => {
        setBusy(true)
        try {
          await api.deleteBeneficiary(id)
          setBeneficiaries(await api.beneficiaries())
          notify('Beneficiary removed.')
        } catch (err) {
          setAppError(err.message)
        } finally {
          setBusy(false)
        }
      }}
      onUpdateProfile={handleProfileSave}
      onUploadPhoto={handlePhotoUpload}
      onDeletePhoto={handlePhotoDelete}
      onChangePassword={api.changePassword}
      onReadNotification={async (item) => {
        if (!item.read) await api.readNotification(item.id)
        setCustomerNotifications(await api.notifications())
      }}
      onReadAllNotifications={async () => {
        await api.readAllNotifications()
        setCustomerNotifications(await api.notifications())
      }}
      onDeleteNotification={async (id) => {
        await api.deleteNotification(id)
        setCustomerNotifications(await api.notifications())
      }}
    />
  )
}
