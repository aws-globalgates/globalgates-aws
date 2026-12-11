package com.app.globalgates.controller.mail;

import com.app.globalgates.dto.MemberDTO;
import com.app.globalgates.service.mail.MailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Locale;

@RestController
@RequestMapping("/api/mail")
@RequiredArgsConstructor
@Slf4j
public class MailController {

    // 인증번호 메일 남용 방지: 같은 주소로 1분에 1통, 1시간에 최대 5통
    // (발신 계정이 개인 Gmail이라 대량 발송되면 계정이 스팸 발송자로 정지될 수 있음)
    private static final Duration COOLDOWN = Duration.ofMinutes(1);
    private static final Duration WINDOW = Duration.ofHours(1);
    private static final int MAX_PER_WINDOW = 5;

    private final MailService mailService;
    private final StringRedisTemplate redis;

    @PostMapping("/send-code")
    public ResponseEntity<String> sendCode(@RequestBody MemberDTO memberDTO) {
        String email = memberDTO.getMemberEmail() == null ? "" : memberDTO.getMemberEmail().trim().toLowerCase(Locale.ROOT);
        if (email.isEmpty() || !email.contains("@")) {
            return ResponseEntity.badRequest().body("이메일 주소를 확인해 주세요.");
        }

        Boolean first = redis.opsForValue().setIfAbsent("mail:code:cooldown:" + email, "1", COOLDOWN);
        if (!Boolean.TRUE.equals(first)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body("인증번호는 1분에 한 번만 보낼 수 있어요. 잠시 후 다시 시도해 주세요.");
        }
        String countKey = "mail:code:count:" + email;
        Long count = redis.opsForValue().increment(countKey);
        if (count != null && count == 1L) {
            redis.expire(countKey, WINDOW);
        }
        if (count != null && count > MAX_PER_WINDOW) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body("인증번호 요청이 너무 많아요. 1시간 뒤에 다시 시도해 주세요.");
        }

        // 현재 join 화면은 프론트에서 인증번호를 비교하므로 생성된 코드를 그대로 반환한다.
        log.info("send email code to {} ({}/{} in 1h)", email, count, MAX_PER_WINDOW);
        return ResponseEntity.ok(mailService.sendCode(email));
    }
}
