package com.example.blackspace.Recaptcha;

import com.example.blackspace.Config.LoginAttemptService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class RecaptchaFilter extends OncePerRequestFilter {

    private final RecaptchaService recaptchaService;
    private final LoginAttemptService loginAttemptService;

    public RecaptchaFilter(RecaptchaService recaptchaService, LoginAttemptService loginAttemptService) {
        this.recaptchaService = recaptchaService;
        this.loginAttemptService = loginAttemptService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        boolean isLogin =
                "POST".equalsIgnoreCase(request.getMethod())
                        && "/login".equals(request.getServletPath());

        boolean isRegister =
                "POST".equalsIgnoreCase(request.getMethod())
                        && "/register".equals(request.getServletPath());

        if (isLogin || isRegister) {
            // Check if IP is blocked
            String ip = getClientIp(request);
            if (loginAttemptService.isBlocked(ip)) {
                response.sendRedirect(
                        isLogin
                                ? "/login?blocked=true"
                                : "/register?blocked=true"
                );
                return;
            }

            String captchaResponse = request.getParameter("g-recaptcha-response");

            if (!recaptchaService.verify(captchaResponse)) {
                response.sendRedirect(
                        isLogin
                                ? "/login?captchaError=true"
                                : "/register?captchaError=true"
                );
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private String getClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
