// End-to-end test. Start MySQL (fresh schema.sql), the backend and "npm start" first.
// Run:  npx playwright install chromium   (once)
//       npm run e2e
import { expect, test } from '@playwright/test';

test('customer books a slot and sees it in booking history', async ({ page }) => {
  await page.goto('/login');
  await page.getByLabel('Email').fill('customer@demo.com');
  await page.getByLabel('Password').fill('Password@123');
  await page.locator('button[type=submit]').click();
  await expect(page.getByRole('heading', { name: 'Services' })).toBeVisible();

  await page.getByRole('link', { name: 'Providers' }).click();
  await page.locator('.card', { hasText: 'Dr. Asha Rao' }).getByRole('link').click();

  // pick a day next week that is not a Sunday
  const day = new Date();
  day.setDate(day.getDate() + 7);
  if (day.getDay() === 0) day.setDate(day.getDate() + 1);
  if (day.getMonth() !== new Date().getMonth()) await page.getByRole('button', { name: 'Next month' }).click();
  await page.locator('.mat-calendar-body-cell-content', { hasText: new RegExp(`^\\s*${day.getDate()}\\s*$`) }).click();

  await page.locator('button:not(.full)', { hasText: /\d:\d\d/ }).first().click();
  await page.getByRole('button', { name: 'Book appointment' }).click();

  await expect(page.getByRole('heading', { name: 'Bookings' })).toBeVisible();
  await expect(page.getByText('PENDING').first()).toBeVisible();
});
