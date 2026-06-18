package com.fikratdev.ratelimiter.controller;

import com.fikratdev.ratelimiter.dto.RateLimitResponse;
import com.fikratdev.ratelimiter.service.RateLimiterService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rate-limit")
@RequiredArgsConstructor
public class RateLimiterController {

    private final RateLimiterService rateLimiterService;

    @PostMapping("/consume")
    public ResponseEntity<RateLimitResponse> consume(@RequestParam String clientId) {
        RateLimitResponse response = rateLimiterService.consume(clientId);
        return ResponseEntity
                .status(response.allowed() ? HttpStatus.OK : HttpStatus.TOO_MANY_REQUESTS)
                .body(response);
    }

    @PostMapping("/check")
    public ResponseEntity<RateLimitResponse> check(@RequestParam String clientId) {
        RateLimitResponse response = rateLimiterService.check(clientId);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{clientId}")
    public ResponseEntity<Void> reset(@PathVariable String clientId) {
        rateLimiterService.reset(clientId);
        return ResponseEntity.noContent().build();
    }
}
