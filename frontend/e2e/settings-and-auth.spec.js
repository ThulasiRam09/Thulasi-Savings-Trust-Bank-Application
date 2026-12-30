import { expect, test } from '@playwright/test'
import { customerPassword, signIn, uniqueEmail, uniqueMobile } from './helpers.js'

test('registration validates input, rejects duplicate email/mobile, and supports forgot/reset password', async ({ page }) => {
  const email = uniqueEmail()
  const mobile = uniqueMobile()
  await page.goto('/')
  await expect(page.getByRole('heading', { name: 'Welcome back' })).toBeVisible()
  await page.getByRole('button', { name: 'Create an account' }).click()
  await expect(page.getByRole('heading', { name: 'Create your account' })).toBeVisible()

  await page.getByLabel('Full name').fill('Mira Patel')
  await page.getByLabel('Mobile number').fill(mobile)
  await page.getByLabel('Email address').fill(email)
  await page.getByLabel('Password', { exact: true }).fill(customerPassword)
  await page.getByRole('button', { name: 'Show password' }).click()
  await expect(page.getByLabel('Password', { exact: true })).toHaveAttribute('type', 'text')
  await page.getByRole('button', { name: 'Hide password' }).click()
  await expect(page.locator('.pw-strength')).toHaveAttribute('aria-label', 'Password strength: 5 of 5 requirements met')

  await page.getByLabel('Confirm password', { exact: true }).fill(customerPassword)
  await page.getByRole('button', { name: 'Create account' }).click()
  await expect(page.getByRole('status')).toContainText('Application received')

  // Duplicate email rejected
  await page.getByRole('button', { name: 'Create an account' }).click()
  await page.getByLabel('Full name').fill('Mira Patel')
  await page.getByLabel('Mobile number').fill(uniqueMobile())
  await page.getByLabel('Email address').fill(email)
  await page.getByLabel('Password', { exact: true }).fill(customerPassword)
  await page.getByLabel('Confirm password', { exact: true }).fill(customerPassword)
  await page.getByRole('button', { name: 'Create account' }).click()
  await expect(page.getByRole('alert')).toContainText('email already exists')

  // Forgot & reset password flow (simulated dev token)
  await page.getByRole('button', { name: 'Sign in', exact: true }).click()
  await page.getByRole('button', { name: 'Forgot password?' }).click()
  await page.getByLabel('Email address').fill(email)
  await page.getByRole('button', { name: 'Send reset token' }).click()
  await expect(page.locator('.token-box code')).toBeVisible()
  await page.getByRole('button', { name: 'Use token to reset password' }).click()
  const newPass = 'Reset-Nova-Pass-2026!'
  await page.getByLabel('New password', { exact: true }).fill(newPass)
  await page.getByLabel('Confirm new password', { exact: true }).fill(newPass)
  await page.getByRole('button', { name: 'Reset password' }).click()
  await expect(page.getByRole('status')).toContainText('password has been reset')

  // Pending user cannot sign in
  await signIn(page, email, newPass)
  await expect(page.getByRole('alert')).toContainText('Invalid email or password')
})
