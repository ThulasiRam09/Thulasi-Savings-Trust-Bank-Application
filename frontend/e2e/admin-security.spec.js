import { expect, test } from '@playwright/test'
import {
  customerPassword,
  openUserDetails,
  registerCustomer,
  signIn,
  signInAdmin,
  uniqueEmail,
} from './helpers.js'

test('administrator activates customer with audit trail while customer access stays isolated', async ({ page }) => {
  const email = uniqueEmail()
  await registerCustomer(page, 'Nila Customer', email)
  await signInAdmin(page)

  await openUserDetails(page, email)
  const details = page.locator('.admin-detail-panel')
  await expect(details.getByRole('heading', { name: 'Nila Customer' })).toBeVisible()
  await details.getByRole('button', { name: 'Activate access' }).click()
  await page.getByRole('dialog').getByLabel(/Reason/).fill('Identity verified for onboarding')
  await page.getByRole('dialog').getByRole('button', { name: 'Confirm' }).click()
  await expect(details.getByText('ACTIVE', { exact: true })).toBeVisible()

  await page.getByRole('button', { name: 'Bank Settings', exact: true }).click()
  await expect(page.getByRole('heading', { name: 'Bank Settings' })).toBeVisible()
  await page.getByRole('button', { name: 'Sign out' }).click()

  await signIn(page, email, customerPassword)
  await expect(page.getByRole('heading', { name: /Nila/ })).toBeVisible()
  const adminStatus = await page.evaluate(async () => {
    const response = await fetch('/api/admin/overview', { credentials: 'include' })
    return response.status
  })
  expect(adminStatus).toBe(403)
})

test('customer management searches partial names, combines status, and clears filters', async ({ page }) => {
  const email = await registerCustomer(page, 'Thulasiram Kumar')
  await signInAdmin(page)
  await page.getByRole('button', { name: 'Customers', exact: true }).click()

  const search = page.getByLabel('Search users')
  await search.fill('  RAM  ')
  await search.press('Enter')
  const row = page.locator('tr').filter({ hasText: email })
  await expect(row).toContainText('Thulasiram Kumar')

  await page.getByLabel('Filter users by status').selectOption('PENDING')
  await page.getByRole('button', { name: 'Search', exact: true }).click()
  await expect(row).toContainText('Thulasiram Kumar')

  await page.getByLabel('Filter users by status').selectOption('ACTIVE')
  await page.getByRole('button', { name: 'Search', exact: true }).click()
  await expect(page.getByText('No customers found')).toBeVisible()

  await page.getByRole('button', { name: 'Clear', exact: true }).click()
  await expect(page.getByText('No customers found')).toHaveCount(0)
})
