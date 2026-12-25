import { test, expect } from '@playwright/test';

test('draft CRUD survives page reloads', async ({ page }) => {
  const title = 'درس آزمایشی';
  const edited = 'درس ویرایش شده';
  await page.goto('http://127.0.0.1:8080/');
  await page.locator('[name=code]').fill('E2E-101');
  await page.locator('[name=title]').fill(title);
  await page.getByRole('button', { name: 'ایجاد درس', exact: true }).click();
  const draft = page.locator('article').filter({hasText: 'E2E-101'});
  await expect(draft.locator('h3')).toHaveText(title);
  await page.reload();
  await expect(draft.locator('h3')).toHaveText(title);
  await draft.locator('[name=newTitle]').fill(edited);
  await draft.getByText('ذخیره').click();
  await expect(draft.locator('h3')).toHaveText(edited);
  await page.reload();
  await expect(draft.locator('h3')).toHaveText(edited);
  await draft.getByText('حذف').click();
  await expect(draft).toHaveCount(0);
  await page.reload();
  await expect(page.locator('article').filter({hasText:'CS101'})).toBeVisible();
  await expect(draft).toHaveCount(0);
});
