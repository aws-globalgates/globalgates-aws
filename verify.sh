#!/usr/bin/env bash
# 사용법: ./verify.sh [unit|integration|e2e|all]   (기본값 unit)
set -euo pipefail
cd "$(dirname "$0")"
stage="${1:-unit}"
lock="${TMPDIR:-/tmp}/globalgates-e2e.lock"

# 맥에서 JAVA_HOME 이 옛 경로를 가리키는 경우가 있어 17을 직접 찾는다
if [ -x /usr/libexec/java_home ]; then
  JAVA_HOME="$(/usr/libexec/java_home -v 17)"
  export JAVA_HOME
fi

compose() { docker compose -p globalgates-e2e -f e2e/docker-compose.yml "$@"; }

# 동시에 두 번 돌리면 서로의 컨테이너를 지우므로 하나만 허용한다
take_lock() {
  if ! mkdir "$lock" 2>/dev/null; then
    if kill -0 "$(cat "$lock/pid" 2>/dev/null)" 2>/dev/null; then
      echo "다른 verify.sh 가 실행 중입니다." >&2; exit 1
    fi
  fi
  infra=1
  echo $$ > "$lock/pid"
}

finish() {
  local status=$?
  trap - EXIT
  trap '' INT TERM   # 정리 도중에 끊겨 컨테이너가 남지 않게 한다
  if [ -n "${infra:-}" ]; then
    compose down -v --remove-orphans >/dev/null || { echo "테스트 컨테이너 정리 실패" >&2; [ "$status" -ne 0 ] || status=1; }
    rm -rf "$lock"
  fi
  if [ "$status" -eq 0 ]; then
    echo "✅ $stage 통과"
    echo "ℹ️  아직 실행하지 않는 테스트가 있다: build.gradle 의 knownBroken(5개), needsInfra(예전 DB 테스트)"
  else
    echo "❌ $stage 실패 (종료 코드 $status)" >&2
  fi
  exit "$status"
}
trap finish EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

start_infra() {
  take_lock
  # shellcheck source=e2e/test-env.sh
  source e2e/test-env.sh
  compose --progress quiet down -v   # 매번 빈 DB + 시드에서 시작
  compose --progress quiet up -d --wait
}

unit()        { ./gradlew unitTest; }
integration() { ./gradlew integrationTest; }
e2e() {
  ./gradlew bootJar
  (cd e2e && npm ci --silent && npx playwright install chromium && npx playwright test)
}

case "$stage" in
  unit)        unit ;;
  integration) start_infra; integration ;;
  e2e)         start_infra; e2e ;;
  all)         unit; start_infra; integration; e2e ;;
  *) echo "사용법: ./verify.sh [unit|integration|e2e|all]" >&2; exit 2 ;;
esac
