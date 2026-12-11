package com.app.globalgates.controller.mail;

import com.app.globalgates.dto.MemberDTO;
import com.app.globalgates.service.mail.MailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MailControllerTest {

    @Mock
    private MailService mailService;

    @Mock
    private StringRedisTemplate redis;

    @Mock
    private ValueOperations<String, String> ops;

    @InjectMocks
    private MailController mailController;

    @BeforeEach
    void setUp() {
        when(redis.opsForValue()).thenReturn(ops);
    }

    private MemberDTO member(String email) {
        MemberDTO memberDTO = new MemberDTO();
        memberDTO.setMemberEmail(email);
        return memberDTO;
    }

    @Test
    void sendCode_returnsCodeFromService() {
        when(ops.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        when(ops.increment(eq("mail:code:count:user@example.com"))).thenReturn(1L);
        when(mailService.sendCode("user@example.com")).thenReturn("123456");

        ResponseEntity<String> result = mailController.sendCode(member("user@example.com"));

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals("123456", result.getBody());
        verify(mailService).sendCode("user@example.com");
    }

    @Test
    void sendCode_withinCooldown_returns429WithoutSending() {
        when(ops.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);

        ResponseEntity<String> result = mailController.sendCode(member("user@example.com"));

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, result.getStatusCode());
        verify(mailService, never()).sendCode(anyString());
    }

    @Test
    void sendCode_overHourlyLimit_returns429WithoutSending() {
        when(ops.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        when(ops.increment(eq("mail:code:count:user@example.com"))).thenReturn(6L);

        ResponseEntity<String> result = mailController.sendCode(member("user@example.com"));

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, result.getStatusCode());
        verify(mailService, never()).sendCode(anyString());
    }
}
