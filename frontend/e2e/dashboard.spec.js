import { expect, test } from '@playwright/test'
import {
  approveAndOpenSavingsAccount,
  customerPassword,
  registerCustomer,
  signIn,
  signInAdmin,
  uniqueEmail,
} from './helpers.js'

test('approved customer sees database-backed dashboard, toggles theme, and manages profile photo', async ({ page }) => {
  const email = uniqueEmail()
  await registerCustomer(page, 'Asha Iyer', email)
  await signInAdmin(page)
  await approveAndOpenSavingsAccount(page, email, 2400)
  await page.getByRole('button', { name: 'Sign out' }).click()

  await signIn(page, email, customerPassword)
  await expect(page.getByRole('heading', { name: /Asha/ })).toBeVisible()
  await expect(page.locator('.hero-amount')).toContainText('2,400.00')

  // Theme toggle saves preference across reload
  await page.getByRole('button', { name: 'Switch to light theme' }).click()
  await expect(page.locator('html')).toHaveAttribute('data-theme', 'light')
  await page.reload()
  await expect(page.locator('html')).toHaveAttribute('data-theme', 'light')

  // Profile photo upload and removal
  await page.getByRole('button', { name: 'Profile & Security' }).click()
  await expect(page.getByRole('heading', { name: 'Profile & Security' })).toBeVisible()
  const pngDataUrl = await page.evaluate(() => {
    const canvas = document.createElement('canvas')
    canvas.width = 2
    canvas.height = 2
    const context = canvas.getContext('2d')
    context.fillStyle = '#7564F5'
    context.fillRect(0, 0, 2, 2)
    return canvas.toDataURL('image/png')
  })

  await page.locator('input[type="file"]').setInputFiles({
    name: 'profile.png',
    mimeType: 'image/png',
    buffer: Buffer.from(pngDataUrl.split(',')[1], 'base64'),
  })
  await expect(page.locator('.profile-card .avatar img')).toBeVisible()
  await page.reload()
  await expect(page.locator('.profile-card .avatar img')).toBeVisible()
  await page.getByRole('button', { name: 'Remove photo' }).click()
  await expect(page.getByText('Upload photo')).toBeVisible()

  await page.getByRole('button', { name: 'Sign out' }).click()
  await page.goto('/#transfer')
  await expect(page.getByRole('heading', { name: 'Welcome back' })).toBeVisible()
})

test('customers deposit and withdraw immediately and view receipt', async ({ page }) => {
  const email = uniqueEmail()
  await registerCustomer(page, 'Mira Shah', email)
  await signInAdmin(page)
  await approveAndOpenSavingsAccount(page, email, 2400)
  await page.getByRole('button', { name: 'Sign out' }).click()

  await signIn(page, email, customerPassword)
  await page.locator('.quick-btn').filter({ hasText: 'Deposit Funds' }).click()
  await page.getByLabel('Amount (INR)').fill('125.50')
  await page.getByRole('button', { name: 'Review deposit' }).click()
  await page.getByRole('dialog').getByRole('button', { name: 'Confirm deposit' }).click()
  await expect(page.getByRole('dialog').getByRole('heading', { name: 'Transaction Receipt' })).toBeVisible()
  await page.getByRole('dialog').getByRole('button', { name: 'Close' }).click()

  await page.getByRole('button', { name: 'Dashboard', exact: true }).click()
  await expect(page.locator('.hero-amount')).toContainText('2,525.50')

  await page.locator('.quick-btn').filter({ hasText: 'Withdraw Funds' }).click()
  await page.getByLabel('Amount (INR)').fill('25.50')
  await page.getByRole('button', { name: 'Review withdrawal' }).click()
  await page.getByRole('dialog').getByRole('button', { name: 'Confirm withdrawal' }).click()
  await expect(page.getByRole('dialog').getByRole('heading', { name: 'Transaction Receipt' })).toBeVisible()
  await page.getByRole('dialog').getByRole('button', { name: 'Close' }).click()

  await page.getByRole('button', { name: 'Dashboard', exact: true }).click()
  await expect(page.locator('.hero-amount')).toContainText('2,500.00')

  // Verify mobile responsive layout (390x844)
  await page.setViewportSize({ width: 390, height: 844 })
  await expect(page.getByRole('button', { name: 'Open navigation' })).toBeVisible()
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth > window.innerWidth + 1)
  expect(overflow).toBe(false)
})
