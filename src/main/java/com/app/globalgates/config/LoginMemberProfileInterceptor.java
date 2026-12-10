package com.app.globalgates.config;

import com.app.globalgates.auth.CustomUserDetails;
import com.app.globalgates.dto.MemberDTO;
import com.app.globalgates.dto.MemberProfileFileDTO;
import com.app.globalgates.service.MemberService;
import com.app.globalgates.service.S3Service;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import java.time.Duration;

/**
 * 화면(View)을 렌더링하기 직전에 로그인 회원 정보를 'loginMember' 로 넣어준다.
 * 공통 헤더(사이드바 계정 카드)는 loginMember.fileName 을 이미지 src 로 쓰는데,
 * 일부 컨트롤러는 S3 키를 presigned URL 로 바꾸지 않은 채 넘겨 프로필 사진이 깨졌다.
 * 컨트롤러가 이미 loginMember 를 넣은 경우는 그대로 둔다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginMemberProfileInterceptor implements HandlerInterceptor {
    private final MemberService memberService;
    private final S3Service s3Service;

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView modelAndView) {
        if (modelAndView == null || modelAndView.getViewName() == null
                || modelAndView.getViewName().startsWith("redirect:")
                || modelAndView.getModel().containsKey("loginMember")) {
            return;
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails userDetails)) {
            return;
        }
        try {
            MemberDTO loginMember = memberService.getMember(userDetails.getUsername());
            MemberProfileFileDTO profileFile = memberService.getProfileFile(loginMember.getId());
            loginMember.setFileName(profileFile != null && profileFile.getFileName() != null
                    ? s3Service.getPresignedUrl(profileFile.getFileName(), Duration.ofMinutes(10))
                    : null);
            modelAndView.addObject("loginMember", loginMember);
        } catch (Exception e) {
            // 헤더 프로필 보강 실패가 화면 렌더링을 막지 않도록 기본 이미지로 둔다.
            log.warn("loginMember 프로필 보강 실패: {}", e.getMessage());
        }
    }
}
