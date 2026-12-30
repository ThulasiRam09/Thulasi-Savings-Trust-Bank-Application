import { useState } from 'react'
import { BrandLogo, Icon } from '../components/Icons.jsx'
import { PasswordStrength, ThemeToggle } from '../components/UI.jsx'

export default function AuthPage({
  mode,
  error,
  busy,
  bankSettings,
  theme,
  onToggleTheme,
  onModeChange,
  onLogin,
  onRegister,
  onForgotPassword,
  onResetPassword,
}) {
  const [values, setValues] = useState({
    fullName: '',
    email: '',
    mobile: '',
    password: '',
    confirmPassword: '',
    resetToken: '',
  })
  const [showPassword, setShowPassword] = useState(false)
  const [showConfirm, setShowConfirm] = useState(false)
  const [localError, setLocalError] = useState('')
  const [resetInfo, setResetInfo] = useState(null)

  const bankName = bankSettings?.bankName || 'Thulasi Savings & Trust Bank'
  const tagline = bankSettings?.tagline || 'Digital Banking Simulation'

  const update = (key) => (event) => {
    setLocalError('')
    setValues((current) => ({ ...current, [key]: event.target.value }))
  }

  const switchMode = (nextMode) => {
    setLocalError('')
    onModeChange(nextMode)
  }

  const submit = async (event) => {
    event.preventDefault()
    setLocalError('')

    if (mode === 'login') {
      await onLogin({ email: values.email.trim(), password: values.password })
      return
    }

    if (mode === 'register') {
      if (values.password !== values.confirmPassword) {
        setLocalError('Passwords do not match.')
        return
      }
      await onRegister({
        fullName: values.fullName.trim(),
        email: values.email.trim(),
        mobile: values.mobile.trim(),
        password: values.password,
        confirmPassword: values.confirmPassword,
      })
      return
    }

    if (mode === 'forgot') {
      try {
        const res = await onForgotPassword(values.email.trim())
        setResetInfo(res)
        if (res?.devResetToken) {
          setValues((current) => ({ ...current, resetToken: res.devResetToken }))
        }
      } catch (err) {
        setLocalError(err.message)
      }
      return
    }

    if (mode === 'reset') {
      if (values.password !== values.confirmPassword) {
        setLocalError('Passwords do not match.')
        return
      }
      try {
        await onResetPassword({
          token: values.resetToken.trim(),
          newPassword: values.password,
          confirmPassword: values.confirmPassword,
        })
        setValues((current) => ({ ...current, password: '', confirmPassword: '', resetToken: '' }))
        setResetInfo(null)
        switchMode('login')
      } catch (err) {
        setLocalError(err.message)
      }
    }
  }

  const visibleError = localError || error
  const headings = {
    login: { eyebrow: 'Secure Sign In', title: 'Welcome back', desc: 'Access your accounts, transfers, and statements.' },
    register: { eyebrow: 'Customer Onboarding', title: 'Create your account', desc: 'Open a Thulasi Savings & Trust Bank profile in under a minute.' },
    forgot: { eyebrow: 'Account Recovery', title: 'Forgot password', desc: 'Enter your registered email to receive a one-time reset token.' },
    reset: { eyebrow: 'Account Recovery', title: 'Reset password', desc: 'Enter your reset token and choose a strong new password.' },
  }[mode]

  return (
    <main className="auth-shell">
      <section className="auth-brand-panel">
        <BrandLogo name={bankName} subtitle={tagline} />

        <div className="auth-hero-copy">
          <span className="eyebrow">Private Digital Banking</span>
          <h1>Precision banking, designed for clarity.</h1>
          <p>
            Manage multiple accounts, execute atomic transfers with idempotency protection,
            track real-time ledger activity, and export statements from one unified workspace.
          </p>

          <div className="auth-preview-card" aria-hidden="true">
            <div className="auth-preview-top">
              <span>{bankName}</span>
              <span className="auth-chip" />
            </div>
            <div className="auth-preview-num mono">•••• &nbsp;•••• &nbsp;•••• &nbsp;4820</div>
            <div className="auth-preview-bottom">
              <div>
                <small>Account Tiers</small>
                <b>Savings · Current · Salary</b>
              </div>
              <span className="badge badge-success">
                <span className="badge-dot" /> Protected
              </span>
            </div>
          </div>
        </div>

        <div className="auth-features">
          <div className="auth-feature"><Icon.Shield size={16} /> <span>BCrypt + CSRF + RBAC</span></div>
          <div className="auth-feature"><Icon.Lock size={16} /> <span>Atomic Ledger Engine</span></div>
          <div className="auth-feature"><Icon.Activity size={16} /> <span>Idempotent Transfers</span></div>
        </div>
      </section>

      <section className="auth-form-panel">
        <div className="auth-theme-slot">
          <ThemeToggle theme={theme} onToggle={onToggleTheme} compact />
        </div>

        <div className="auth-card" key={mode}>
          <div className="auth-card-head">
            <span className="eyebrow">{headings.eyebrow}</span>
            <h2>{headings.title}</h2>
            <p>{headings.desc}</p>
          </div>

          {visibleError && (
            <div className="alert alert-error" role="alert">
              <span>{visibleError}</span>
            </div>
          )}

          {mode === 'forgot' && resetInfo && (
            <div className="alert alert-info" role="status">
              <span>{resetInfo.message}</span>
            </div>
          )}

          {mode === 'forgot' && resetInfo?.devResetToken && (
            <div className="token-box">
              <span className="eyebrow">Development Reset Token (SMTP Unconfigured)</span>
              <code className="mono">{resetInfo.devResetToken}</code>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => switchMode('reset')}
              >
                Use token to reset password
              </button>
            </div>
          )}

          <form className="form-stack" onSubmit={submit}>
            {mode === 'register' && (
              <div className="form-row-2">
                <label className="field">
                  <span className="field-label">Full name</span>
                  <input
                    type="text"
                    required
                    maxLength={100}
                    autoComplete="name"
                    placeholder="Asha Iyer"
                    value={values.fullName}
                    onChange={update('fullName')}
                  />
                </label>
                <label className="field">
                  <span className="field-label">Mobile number</span>
                  <input
                    type="tel"
                    required
                    pattern="[0-9]{10}"
                    maxLength={10}
                    inputMode="numeric"
                    autoComplete="tel"
                    placeholder="9876543210"
                    value={values.mobile}
                    onChange={update('mobile')}
                  />
                </label>
              </div>
            )}

            {(mode === 'login' || mode === 'register' || mode === 'forgot') && (
              <label className="field">
                <span className="field-label">Email address</span>
                <input
                  type="email"
                  required
                  maxLength={254}
                  autoComplete="email"
                  placeholder="name@example.com"
                  value={values.email}
                  onChange={update('email')}
                />
              </label>
            )}

            {mode === 'reset' && (
              <label className="field">
                <span className="field-label">Reset token</span>
                <input
                  type="text"
                  required
                  placeholder="Paste your one-time reset token"
                  value={values.resetToken}
                  onChange={update('resetToken')}
                />
              </label>
            )}

            {(mode === 'login' || mode === 'register' || mode === 'reset') && (
              <label className="field">
                <span className="field-label">{mode === 'reset' ? 'New password' : 'Password'}</span>
                <div className="password-input-wrap">
                  <input
                    type={showPassword ? 'text' : 'password'}
                    required
                    minLength={mode === 'login' ? 1 : 8}
                    maxLength={64}
                    pattern={mode === 'login' ? undefined : '^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z\\d\\s]).+$'}
                    autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
                    placeholder={mode === 'login' ? 'Enter your password' : 'Create a strong password'}
                    value={values.password}
                    onChange={update('password')}
                  />
                  <button
                    type="button"
                    className="password-toggle"
                    aria-label={showPassword ? 'Hide password' : 'Show password'}
                    aria-pressed={showPassword}
                    onClick={() => setShowPassword((v) => !v)}
                  >
                    {showPassword ? <Icon.EyeOff size={16} /> : <Icon.Eye size={16} />}
                  </button>
                </div>
              </label>
            )}

            {(mode === 'register' || mode === 'reset') && (
              <>
                <PasswordStrength password={values.password} />
                <label className="field">
                  <span className="field-label">{mode === 'reset' ? 'Confirm new password' : 'Confirm password'}</span>
                  <div className="password-input-wrap">
                    <input
                      type={showConfirm ? 'text' : 'password'}
                      required
                      minLength={8}
                      maxLength={64}
                      autoComplete="new-password"
                      placeholder="Re-enter password"
                      value={values.confirmPassword}
                      onChange={update('confirmPassword')}
                    />
                    <button
                      type="button"
                      className="password-toggle"
                      aria-label={showConfirm ? 'Hide confirm password' : 'Show confirm password'}
                      aria-pressed={showConfirm}
                      onClick={() => setShowConfirm((v) => !v)}
                    >
                      {showConfirm ? <Icon.EyeOff size={16} /> : <Icon.Eye size={16} />}
                    </button>
                  </div>
                </label>
              </>
            )}

            {mode === 'login' && (
              <div style={{ display: 'flex', justifyContent: 'flex-end', marginTop: -6 }}>
                <button type="button" className="link-btn" onClick={() => switchMode('forgot')}>
                  Forgot password?
                </button>
              </div>
            )}

            <button type="submit" className="btn btn-primary btn-block" disabled={busy}>
              {busy ? 'Please wait…' : {
                login: 'Sign in',
                register: 'Create account',
                forgot: 'Send reset token',
                reset: 'Reset password',
              }[mode]}
            </button>
          </form>

          <div className="auth-switch">
            {mode === 'login' && (
              <>
                <span>New to {bankName}?</span>
                <button type="button" className="link-btn" onClick={() => switchMode('register')}>
                  Create an account
                </button>
              </>
            )}
            {mode === 'register' && (
              <>
                <span>Already have an account?</span>
                <button type="button" className="link-btn" onClick={() => switchMode('login')}>
                  Sign in
                </button>
              </>
            )}
            {(mode === 'forgot' || mode === 'reset') && (
              <>
                <button type="button" className="link-btn" onClick={() => switchMode('login')}>
                  Back to sign in
                </button>
                {mode === 'forgot' && (
                  <>
                    <span>·</span>
                    <button type="button" className="link-btn" onClick={() => switchMode('reset')}>
                      Have a token?
                    </button>
                  </>
                )}
              </>
            )}
          </div>

          <p className="sim-note">
            <Icon.Shield size={14} />
            <span>Banking simulation environment. Do not use real bank credentials or sensitive financial data.</span>
          </p>
        </div>
      </section>
    </main>
  )
}
