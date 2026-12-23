import { expect, test } from '@playwright/test';
import { historyTexts, login, message, openRoom, send } from './chat-page';

const records = (from: number, to: number) =>
  Array.from({ length: to - from + 1 }, (_, i) => `기록 ${String(from + i).padStart(2, '0')}`);

test('보낸 메시지가 상대 화면에 바로 뜨고 새로고침해도 남아 있다', async ({ browser }) => {
  const sender = await (await browser.newContext()).newPage();
  const receiver = await (await browser.newContext()).newPage();
  await login(sender, 'chat-sender');
  await login(receiver, 'chat-receiver');
  await openRoom(receiver, '보내는이');
  await openRoom(sender, '받는이');

  const text = `안녕하세요 ${Date.now()}`;
  await send(sender, text);

  // 실시간 전달
  await expect(message(sender, text)).toBeVisible();
  await expect(message(receiver, text)).toBeVisible();

  // 화면에만 뜨고 DB에는 없는 상태가 아닌지 다시 읽어서 확인
  await openRoom(receiver, '보내는이');
  await expect(message(receiver, text)).toBeVisible();
});

test('노트북 화면에서 전송 버튼을 눌러 보낼 수 있다', async ({ page }) => {
  await login(page, 'chat-sender');
  await openRoom(page, '받는이');

  const text = `버튼으로 전송 ${Date.now()}`;
  await page.getByPlaceholder('대화하기').pressSequentially(text);
  await page.locator('.Submit-Button').click();

  await expect(message(page, text)).toBeVisible();
});

test('메시지가 50건을 넘으면 최신 메시지가 보인다', async ({ page }) => {
  await login(page, 'history-reader');
  await openRoom(page, '기록상대');

  await expect(message(page, '기록 60')).toBeInViewport(); // 맨 아래로 스크롤된 상태인지까지 본다
  // 개수만 세면 중간이 빠지거나 순서가 바뀌어도 모르므로 11~60 전체를 순서대로 비교한다
  expect(await historyTexts(page)).toEqual(records(11, 60));
});

test('이전 메시지 보기를 누르면 가장 오래된 메시지까지 나온다', async ({ page }) => {
  await login(page, 'history-reader');
  await openRoom(page, '기록상대');
  await expect(message(page, '기록 60')).toBeVisible();

  await page.getByRole('button', { name: '이전 메시지 보기' }).click();
  await expect(message(page, '기록 01')).toHaveCount(1);
  expect(await historyTexts(page)).toEqual(records(1, 60));
});
