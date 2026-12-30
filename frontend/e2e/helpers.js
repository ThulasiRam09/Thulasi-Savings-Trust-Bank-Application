export const customerPassword = 'Strong-Passphrase-2026!'
export const adminEmail = 'admin@test.invalid'
export const adminPassword = 'Test-Admin-Password-12!'

export function uniqueEmail() {
  return `customer-${crypto.randomUUID()}@example.invalid`
}

export function uniqueMobile() {
  const random = Math.floor(100000000 + Math.random() * 899999999)
  return `9${random}`
}

export async function registerCustomer(page, fullName, email = uniqueEmail(), mobile = uniqueMobile()) {
  await page.goto('/')
  await page.getByRole('button', { name: 'Create an account' }).click()
  await page.getByLabel('Full name').fill(fullName)
  await page.getByLabel('Mobile number').fill(mobile)
  await page.getByLabel('Email address').fill(email)
  await page.getByLabel('Password', { exact: true }).fill(customerPassword)
  await page.getByLabel('Confirm password', { exact: true }).fill(customerPassword)
  await page.getByRole('button', { name: 'Create account' }).click()
  await page.getByRole('status').getByText('Application received').waitFor()
  return email
}

export async function signIn(page, email, password) {
  await page.getByLabel('Email address').fill(email)
  await page.getByLabel('Password', { exact: true }).fill(password)
  await page.getByRole('button', { name: 'Sign in', exact: true }).click()
}

export async function signInAdmin(page) {
  await signIn(page, adminEmail, adminPassword)
  await page.getByRole('heading', { name: 'Administration Overview' }).waitFor()
}

export async function openUserDetails(page, email) {
  await page.getByRole('button', { name: 'Customers', exact: true }).click()
  await page.getByLabel('Search users').fill(email)
  await page.getByLabel('Search users').press('Enter')
  const row = page.locator('tr').filter({ hasText: email })
  await row.getByRole('button', { name: 'View details' }).click()
  await page.locator('.admin-detail-panel').getByText(email, { exact: false }).waitFor()
}

export async function approveAndOpenSavingsAccount(page, email, amount) {
  await openUserDetails(page, email)
  const details = page.locator('.admin-detail-panel')
  const activateButton = details.getByRole('button', { name: 'Activate access' })
  if (await activateButton.count()) {
    await activateButton.click()
    await page.getByRole('dialog').getByRole('button', { name: 'Confirm' }).click()
  }
  await details.getByText('ACTIVE', { exact: true }).waitFor()
  await details.getByRole('button', { name: 'Open account' }).click()
  const dialog = page.getByRole('dialog')
  await dialog.getByLabel('Opening deposit (INR, optional)').fill(String(amount))
  if (Number(amount) > 0) {
    await dialog.getByLabel(/I confirm the opening funds/).check()
  }
  await dialog.getByRole('button', { name: 'Open account', exact: true }).click()
  await page.getByRole('status').getByText('Account opened').waitFor()
  const text = await details.locator('.beneficiary-card .mono').first().textContent()
  return text.trim()
}
