import { expect, type Page } from '@playwright/test';

const PASSWORD = 'e2e-only-password'; // seed.sql 의 가짜 계정 비밀번호

export async function login(page: Page, handle: string) {
  await page.goto('/member/login');
  await page.locator('#btn-login').click();
  await page.locator('#loginIdentity').fill(`${handle}@e2e.test`);
  await page.locator('#login-modal').getByRole('button', { name: '다음' }).click();
  await page.locator('#passwordInput').fill(PASSWORD);
  // 주소만 보면 메인 화면이 500 이어도 통과하므로 응답까지 확인한다
  const main = page.waitForResponse((r) => new URL(r.url()).pathname === '/main/main');
  await page.getByRole('button', { name: '로그인하기' }).click();
  expect((await main).status()).toBe(200);
  await page.waitForURL('**/main/main');
}

/** 상대 이름으로 방을 열고, 실시간 구독 요청이 나갈 때까지 기다린다. */
export async function openRoom(page: Page, partnerName: string) {
  const subscribed = page.waitForEvent('websocket', (ws) => ws.url().includes('/ws/chat'))
    .then((ws) => ws.waitForEvent('framesent', (f) => /SUBSCRIBE[\s\S]*\/topic\/room\.\d+/.test(String(f.payload))));
  await page.goto('/chat');
  await subscribed;
  await page.locator('.UserList-EachUser').filter({ hasText: partnerName }).click();
  // 대화 내역을 다 그린 뒤에 입력창이 보인다. 그 전에 입력하면 글자가 사라진다.
  await expect(page.getByPlaceholder('대화하기')).toBeVisible();
}

export const message = (page: Page, text: string) =>
  page.locator('[data-message-id]').getByText(text, { exact: true });

/** 화면에 그려진 '기록 NN' 메시지를 위에서부터 읽는다. */
export const historyTexts = (page: Page) =>
  page.locator('[data-message-id]').getByText(/^기록 \d+$/).allTextContents()
    .then((texts) => texts.map((t) => t.trim()));

export async function send(page: Page, text: string) {
  await page.getByPlaceholder('대화하기').pressSequentially(text);
  await page.getByPlaceholder('대화하기').press('Enter');
}
