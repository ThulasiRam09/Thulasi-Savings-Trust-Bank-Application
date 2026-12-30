import { expect, test } from '@playwright/test'
import {
  approveAndOpenSavingsAccount,
  customerPassword,
  registerCustomer,
  signIn,
  signInAdmin,
  uniqueEmail,
} from './helpers.js'

test('verified internal transfer updates balances and opens downloadable receipt', async ({ page }) => {
  const senderEmail = uniqueEmail()
  const recipientEmail = uniqueEmail()
  await registerCustomer(page, 'Ravi Sender', senderEmail)
  await registerCustomer(page, 'Leela Recipient', recipientEmail)

  await signInAdmin(page)
  await approveAndOpenSavingsAccount(page, senderEmail, 2400)
  const recipientAccount = await approveAndOpenSavingsAccount(page, recipientEmail, 600)
  await page.getByRole('button', { name: 'Sign out' }).click()

  await signIn(page, senderEmail, customerPassword)
  const nav = page.getByRole('navigation', { name: 'Customer navigation' })
  await nav.getByRole('button', { name: 'Transfer', exact: true }).click()
  await page.getByLabel('Recipient account number').fill(recipientAccount)
  await page.getByRole('button', { name: 'Verify', exact: true }).click()
  await expect(page.locator('.recipient-card')).toContainText('Verified')

  await page.getByLabel('Amount (INR)').fill('500')
  await page.getByLabel('Remarks (optional)').fill('Playwright transfer')
  await page.getByRole('button', { name: 'Review transfer' }).click()
  const dialog = page.getByRole('dialog')
  await expect(dialog.getByRole('heading', { name: 'Confirm Transfer' })).toBeVisible()
  await dialog.getByRole('button', { name: 'Confirm transfer' }).click()
  await expect(page.getByRole('dialog').getByRole('heading', { name: 'Transaction Receipt' })).toBeVisible()
  await page.getByRole('dialog').getByRole('button', { name: 'Close' }).click()

  await nav.getByRole('button', { name: 'Transactions', exact: true }).click()
  await expect(page.getByText('Playwright transfer')).toBeVisible()
  await nav.getByRole('button', { name: 'Dashboard', exact: true }).click()
  await expect(page.locator('.hero-amount')).toContainText('1,900.00')
})
