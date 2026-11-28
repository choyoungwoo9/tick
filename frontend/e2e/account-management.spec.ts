import { expect, test } from '@playwright/test';

test('계좌를 개설하고 입출금 결과를 새로고침 후에도 확인한다', async ({ page }) => {
  const accountName = 'E2E 모의 계좌';

  await page.goto('/#/accounts');
  await expect(page.getByRole('heading', { name: '계좌 관리' })).toBeVisible();

  await page.getByRole('button', { name: '모의 계좌 개설', exact: true }).click();
  await page.getByRole('textbox', { name: '계좌 이름' }).fill(accountName);
  await page.getByRole('button', { name: '계좌 개설 확인' }).click();

  const accountSelector = page.getByRole('combobox', { name: '입출금 계좌 선택' });
  await expect(accountSelector.locator('option:checked')).toContainText(accountName);
  await expect(accountSelector.locator('option:checked')).toContainText('TICK 2000-');

  await page.getByRole('textbox', { name: '입금 금액' }).fill('1000');
  await page.getByRole('button', { name: '입금 내용 확인' }).click();
  await page.getByRole('dialog').getByRole('button', { name: '입금 확인' }).click();
  await page.getByRole('dialog').getByRole('button', { name: '내역 확인' }).click();

  await page.getByRole('group', { name: '입금 출금 선택' }).getByRole('button', { name: '출금' }).click();
  await page.getByRole('textbox', { name: '출금 금액' }).fill('200');
  await page.getByRole('button', { name: '출금 내용 확인' }).click();
  await page.getByRole('dialog').getByRole('button', { name: '출금 확인' }).click();
  await page.getByRole('dialog').getByRole('button', { name: '내역 확인' }).click();

  await page.reload();

  const history = page.getByRole('region', { name: '입출금 내역' });
  const rows = history.getByRole('row');
  await expect(accountSelector.locator('option:checked')).toContainText(accountName);
  await expect(page.locator('.banking-stats .stat-card').first()).toContainText('800원');
  await expect(rows).toHaveCount(3);
  await expect(rows.nth(1)).toContainText('출금');
  await expect(rows.nth(1)).toContainText('200원');
  await expect(rows.nth(1)).toContainText('800원');
  await expect(rows.nth(2)).toContainText('입금');
  await expect(rows.nth(2)).toContainText('1,000원');
});
