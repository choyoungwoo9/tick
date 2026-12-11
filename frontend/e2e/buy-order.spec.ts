import { expect, test } from '@playwright/test';

test('선택한 계좌에서 매수 접수와 거절을 확인하고 현금과 주문 상세를 다시 조회한다', async ({ page }) => {
  const accountName = 'E2E 매수 계좌';
  await page.goto('/#/accounts');
  await page.getByRole('button', { name: '모의 계좌 개설', exact: true }).click();
  await page.getByRole('textbox', { name: '계좌 이름' }).fill(accountName);
  await page.getByRole('button', { name: '계좌 개설 확인' }).click();
  const accountSelector = page.getByRole('combobox', { name: '입출금 계좌 선택' });
  await expect(accountSelector.locator('option:checked')).toContainText(accountName);
  const accountId = await accountSelector.inputValue();

  await page.getByRole('textbox', { name: '입금 금액' }).fill('200000');
  await page.getByRole('button', { name: '입금 내용 확인' }).click();
  await page.getByRole('dialog').getByRole('button', { name: '입금 확인' }).click();
  await page.getByRole('dialog').getByRole('button', { name: '내역 확인' }).click();

  await page.getByRole('link', { name: '주문하기' }).click();
  await expect(page.getByRole('combobox', { name: '주문 계좌' }).locator('option:checked')).toContainText(accountName);
  const price = page.getByRole('textbox', { name: '주문 가격' });
  await price.fill('49950');
  await page.getByRole('button', { name: '주문 가격 한 호가 늘리기' }).click();
  await expect(price).toHaveValue('50000');
  await price.fill('100000');
  const buy = page.getByRole('button', { name: '삼성전자 매수하기' });
  const dialog = page.getByRole('dialog');

  await buy.click();
  await expect(dialog.getByText('100,015원')).toBeVisible();
  await dialog.getByRole('button', { name: '주문 확인' }).click();
  await expect(dialog.getByRole('heading', { name: '주문 상세' })).toBeVisible();
  await expect(dialog.getByText('접수 확정', { exact: true })).toBeVisible();
  await dialog.getByRole('button', { name: '닫기', exact: true }).last().click();

  await expect(page.locator('.ticket-available')).toContainText('99,985원');
  await buy.click();
  await dialog.getByRole('button', { name: '주문 확인' }).click();
  await expect(page.getByRole('alert')).toContainText('주문 가능 금액이 부족합니다.');

  await page.getByRole('link', { name: '내 계좌', exact: true }).click();
  for (const [label, amount] of [['보유 현금', '200,000원'], ['예약 현금', '100,015원'], ['주문 가능 금액', '99,985원']]) {
    await expect(page.locator('.stat-card').filter({ hasText: label })).toContainText(amount);
  }

  await page.reload();
  await page.getByRole('link', { name: '주문하기' }).click();
  await page.getByRole('combobox', { name: '주문 계좌' }).selectOption(accountId);
  await expect(page.locator('.ticket-available')).toContainText('99,985원');
  await page.getByRole('link', { name: '내 계좌', exact: true }).click();
  await expect(page.locator('.stat-card').filter({ hasText: '예약 현금' })).toContainText('100,015원');
  await page.getByRole('link', { name: '주문 · 체결' }).click();
  await expect(page.getByRole('table').getByRole('row')).toHaveCount(2);
  await page.getByRole('button', { name: '상세', exact: true }).click();
  await expect(dialog.getByText('100,015원')).toBeVisible();
  await expect(dialog.getByText('당일 유효')).toBeVisible();
});
