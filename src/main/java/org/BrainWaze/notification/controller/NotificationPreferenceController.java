package org.BrainWaze.notification.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.BrainWaze.notification.dto.NotificationPreferenceRequest;
import org.BrainWaze.notification.dto.NotificationPreferenceResponse;

import org.BrainWaze.notification.service.NotificationPreferenceService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications/preferences")
@RequiredArgsConstructor
public class NotificationPreferenceController {

    private final NotificationPreferenceService preferenceService;

    @GetMapping
    public ResponseEntity<NotificationPreferenceResponse> getPreferences(
            Authentication  authentication
    ) {

        Long userId = Long.valueOf(authentication.getName());
        NotificationPreferenceResponse response =
                preferenceService.getPreferences(userId);

        return ResponseEntity.ok(response);
    }

    @PutMapping
    public ResponseEntity<NotificationPreferenceResponse> updatePreferences(
            Authentication authentication,
            @Valid @RequestBody NotificationPreferenceRequest request) {

        Long userId = Long.valueOf(authentication.getName());
        System.out.print("=========== Updating preferences for user: " + userId);

        NotificationPreferenceResponse response = preferenceService.updatePreferences(userId, request);

        return ResponseEntity.ok(response);
    }
}