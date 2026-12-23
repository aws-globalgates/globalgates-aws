import { defineConfig, devices } from '@playwright/test';

const baseURL = 'http://localhost:28080';

export default defineConfig({
  testDir: './tests',
  // 재시도로 통과한 것을 성공으로 치면 불안정한 테스트가 숨는다
  retries: 0,
  // 앱과 DB를 하나씩만 띄우므로 한 번에 하나씩 실행한다
  workers: 1,
  forbidOnly: true,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: { ...devices['Desktop Chrome'], baseURL, trace: 'retain-on-failure', actionTimeout: 10_000 },
  webServer: {
    // 환경변수는 verify.sh 가 test-env.sh 에서 읽어 넘겨준다
    command: 'java -jar ../build/libs/back-0.0.1-SNAPSHOT.jar > app.log 2>&1',
    url: `${baseURL}/member/login`,
    timeout: 120_000,
    reuseExistingServer: false,
    gracefulShutdown: { signal: 'SIGTERM', timeout: 10_000 },
  },
});
