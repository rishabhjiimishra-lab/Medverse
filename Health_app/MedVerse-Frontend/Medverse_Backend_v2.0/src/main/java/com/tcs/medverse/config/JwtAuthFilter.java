package com.tcs.medverse.config;

import com.tcs.medverse.security.AuthCookieService;
import com.tcs.medverse.security.JwtService;
import com.tcs.medverse.service.DeviceService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String UNAUTHORIZED_MESSAGE = "Unauthorized access. Please login first.";

    private final JwtService jwtService;
    private final DeviceService deviceService;

    /*
     * IMPORTANT:
     * These endpoints must not be filtered by JWT at all.
     * Login/signup/forgot-password APIs do not have access token yet.
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        String method = request.getMethod();

        System.out.println("[JWT_FILTER_CHECK] method=" + method + ", path=" + path);

        if (HttpMethod.OPTIONS.matches(method)) {
            return true;
        }

        if (path.equals("/error")) {
            return true;
        }

        if (path.startsWith("/actuator")) {
            return true;
        }

        if (path.startsWith("/health")) {
            return true;
        }

        if (path.startsWith("/swagger-ui")) {
            return true;
        }

        if (path.startsWith("/v3/api-docs")) {
            return true;
        }

        if (path.startsWith("/ws/chat")) {
            return true;
        }

        if (!HttpMethod.POST.matches(method)) {
            return false;
        }

        boolean publicAuthApi =
                path.startsWith("/api/v1/auth/login")
                        || path.startsWith("/api/v1/auth/signup")
                        || path.startsWith("/api/v1/auth/verify-otp")
                        || path.startsWith("/api/v1/auth/forgot-password")
                        || path.startsWith("/api/v1/auth/reset-password")
                        || path.startsWith("/api/v1/auth/refresh")
                        || path.startsWith("/api/v1/auth/device-management-token")
                        || path.startsWith("/api/v1/learner/auth/register")
                        || path.startsWith("/api/v1/learner/auth/login")
                        || path.startsWith("/api/v1/learner/auth/forgot-password")
                        || path.startsWith("/api/v1/learner/auth/reset-password");

        if (publicAuthApi) {
            System.out.println("[JWT_FILTER_SKIP] public endpoint skipped: " + path);
        }

        return publicAuthApi;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {

        SecurityContextHolder.clearContext();

        String requestPath = request.getServletPath();
        String token = resolveAccessToken(request);

        /*
         * Do not directly send 401 here.
         * If token is missing, allow Spring Security authorization rules
         * to decide whether the endpoint is protected or public.
         */
        if (token == null || token.isBlank()) {
            chain.doFilter(request, response);
            return;
        }

        if (!jwtService.validate(token)) {
            SecurityContextHolder.clearContext();
            writeUnauthorized(response);
            return;
        }

        Claims claims = jwtService.parseClaims(token);

        String authRefId = claims.getSubject();
        String deviceRefId = claims.get("deviceId", String.class);
        String role = claims.get("role", String.class);

        if (role == null || role.isBlank()) {
            role = claims.get("profileType", String.class);
        }

        String scope = claims.get("scope", String.class);

        if (authRefId == null || authRefId.isBlank()) {
            writeUnauthorized(response);
            return;
        }

        if (role == null || role.isBlank()) {
            writeUnauthorized(response);
            return;
        }

        if ("device_management".equals(scope)
                && !requestPath.startsWith("/api/v1/auth/devices")
                && !requestPath.equals("/api/v1/auth/logout-device")) {
            response.sendError(
                    HttpServletResponse.SC_FORBIDDEN,
                    "Device management token cannot access this API"
            );
            return;
        }

        if (!"device_management".equals(scope)) {
            if (deviceRefId == null || deviceRefId.isBlank()) {
                SecurityContextHolder.clearContext();
                writeUnauthorized(response);
                return;
            }

            if (!deviceService.isValidDevice(authRefId, deviceRefId)) {
                SecurityContextHolder.clearContext();
                writeUnauthorized(response);
                return;
            }

            String headerDeviceRefId = request.getHeader("X-Device-Ref-Id");

            if (headerDeviceRefId != null && !headerDeviceRefId.isBlank()) {
                if (!headerDeviceRefId.equals(deviceRefId)) {
                    SecurityContextHolder.clearContext();
                    writeUnauthorized(response);
                    return;
                }

                if (!deviceService.isValidDevice(authRefId, headerDeviceRefId)) {
                    SecurityContextHolder.clearContext();
                    writeUnauthorized(response);
                    return;
                }
            }
        }

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        authRefId,
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + role))
                );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        chain.doFilter(request, response);
    }

    private String resolveAccessToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();

        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (AuthCookieService.ACCESS_TOKEN_COOKIE.equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }

        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }

        return null;
    }

    private void writeUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");

        response.getWriter().write("""
                {
                  "status": 401,
                  "message": "%s",
                  "data": {
                    "error": "%s"
                  }
                }
                """.formatted(UNAUTHORIZED_MESSAGE, UNAUTHORIZED_MESSAGE));
    }
}