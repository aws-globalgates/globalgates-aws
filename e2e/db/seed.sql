-- E2E 전용 데이터. 실제 회원·데모 계정과 무관한 가짜 값만 쓴다.
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- 테스트끼리 데이터를 나눠 쓰지 않도록 테스트마다 회원 두 명과 방 하나를 따로 준다
INSERT INTO tbl_member (member_name, member_email, member_password, member_nickname, member_handle)
SELECT v.name, v.handle || '@e2e.test', crypt('e2e-only-password', gen_salt('bf', 10)), v.name, '@' || v.handle
FROM (VALUES ('보내는이', 'chat-sender'), ('받는이', 'chat-receiver'),
             ('기록보는이', 'history-reader'), ('기록상대', 'history-partner'),
             ('통합발신', 'it-sender'), ('통합수신', 'it-receiver')) AS v(name, handle);

INSERT INTO tbl_conversation (title) VALUES ('e2e-chat'), ('e2e-history'), ('it-chat');

INSERT INTO tbl_conversation_member_rel (conversation_id, sender_id, invited_id)
SELECT c.id, s.id, r.id
FROM (VALUES ('e2e-chat', '@chat-sender', '@chat-receiver'),
             ('e2e-history', '@history-reader', '@history-partner'),
             ('it-chat', '@it-sender', '@it-receiver')) AS v(title, sender, receiver)
JOIN tbl_conversation c ON c.title = v.title
JOIN tbl_member s ON s.member_handle = v.sender
JOIN tbl_member r ON r.member_handle = v.receiver;

INSERT INTO tbl_conversation_setting (conversation_id, member_id)
SELECT conversation_id, sender_id FROM tbl_conversation_member_rel
UNION ALL
SELECT conversation_id, invited_id FROM tbl_conversation_member_rel;

-- 한 페이지(50건)보다 많은 60건
INSERT INTO tbl_message (conversation_id, sender_id, content, created_datetime)
SELECT c.id, m.id, '기록 ' || lpad(n::text, 2, '0'), now() - interval '2 hours' + n * interval '1 minute'
FROM generate_series(1, 60) AS n,
     (SELECT id FROM tbl_conversation WHERE title = 'e2e-history') c,
     (SELECT id FROM tbl_member WHERE member_handle = '@history-partner') m
ORDER BY n;
