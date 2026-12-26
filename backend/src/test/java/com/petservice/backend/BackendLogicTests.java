package com.petservice.backend;

import com.petservice.backend.common.GlobalExceptionHandler;
import com.petservice.backend.common.NotFoundException;
import com.petservice.backend.common.UnauthorizedException;
import com.petservice.backend.security.JwtService;
import com.petservice.backend.store.StoreService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;

import java.lang.reflect.Method;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class BackendLogicTests {

    @Test
    void parseBusinessHoursHandlesStandardAndFallbackValues() {
        LocalTime[] standard = StoreService.parseHours("09:30-19:30");
        assertEquals(LocalTime.of(9, 30), standard[0]);
        assertEquals(LocalTime.of(19, 30), standard[1]);

        LocalTime[] fallback = StoreService.parseHours("invalid");
        assertEquals(LocalTime.of(9, 0), fallback[0]);
        assertEquals(LocalTime.of(19, 0), fallback[1]);
    }

    @Test
    void jwtRoundTripPreservesClaims() {
        JwtService jwt = new JwtService("unit-test-secret-key-at-least-thirty-two-bytes-long", 60);
        String token = jwt.generate(42L, "user@petservice.local", "USER");
        var claims = jwt.parse(token);
        assertEquals("user@petservice.local", claims.getSubject());
        assertEquals(42L, claims.get("userId", Long.class));
        assertEquals("USER", claims.get("role", String.class));
    }

    @Test
    void exceptionHandlerMapsSecurityAndNotFoundStatusCodes() throws Exception {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();

        Method forbidden = GlobalExceptionHandler.class.getDeclaredMethod("forbidden", AccessDeniedException.class);
        forbidden.setAccessible(true);
        var res403 = (org.springframework.http.ResponseEntity<?>) forbidden.invoke(handler, new AccessDeniedException("denied"));
        assertEquals(HttpStatus.FORBIDDEN, res403.getStatusCode());

        Method unauthorized = GlobalExceptionHandler.class.getDeclaredMethod("unauthorized", Exception.class);
        unauthorized.setAccessible(true);
        var res401 = (org.springframework.http.ResponseEntity<?>) unauthorized.invoke(handler, new UnauthorizedException("bad creds"));
        assertEquals(HttpStatus.UNAUTHORIZED, res401.getStatusCode());

        Method notFound = GlobalExceptionHandler.class.getDeclaredMethod("notFound", Exception.class);
        notFound.setAccessible(true);
        var res404 = (org.springframework.http.ResponseEntity<?>) notFound.invoke(handler, new NotFoundException("missing"));
        assertEquals(HttpStatus.NOT_FOUND, res404.getStatusCode());
    }
}
