# 테스트 전용 설정. 전부 가짜 값이라 저장소에 있어도 된다. 실제 키를 여기에 넣지 말 것.
export GG_TEST_ENV=local
# 셸에 남아 있던 SPRING_* 값이 접속 주소를 운영 쪽으로 바꾸지 못하게 먼저 지운다
for name in $(compgen -e SPRING_ || true); do unset "$name"; done
export SERVER_PORT=28080 EC2_HOST=localhost DB_HOST=localhost
export PSQL_PORT=25432 PSQL_DATABASE=globalgates_e2e PSQL_USERNAME=e2e PSQL_PASSWORD=e2e
export REDIS_PORT=26379
export RABBITMQ_PORT=25673 RABBITMQ_USERNAME=e2e RABBITMQ_PASSWORD=e2e
export JWT_SECRET="$(printf 'e2e-only-not-a-real-secret-0123456789' | base64)"

# 외부 서비스는 부르지 않는다. AI 주소는 닫힌 포트라 욕설 검사는 "통과"로 처리된다(fail-open).
export AI_CONTENTS_BASE_URL=http://localhost:9 BOOTPAY_APIURL=http://localhost:9
export AWS_REGION=ap-northeast-2 LIVEKIT_PORT=9
for name in AWS_ACCESS_KEY AWS_SECRET_KEY AWS_BUCKET_NAME MAIL_USERNAME MAIL_PASSWORD \
            SOLAPI_KEY SOLAPI_SECRET BOOTPAY_ID BOOTPAY_PRIVATEKEY INTERNAL_AI_TOKEN \
            KAKAO_CLIENT_ID KAKAO_CLIENT_SECRET NAVER_CLIENT_ID NAVER_CLIENT_SECRET \
            GOOGLE_CLIENT_ID GOOGLE_CLIENT_SECRET FACEBOOK_CLIENT_ID FACEBOOK_CLIENT_SECRET \
            GOOGLE_MAPS_API_KEY KAKAO_MAPS_JS_KEY; do
  export "$name=e2e-fake"
done
