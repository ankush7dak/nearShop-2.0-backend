package com.nearShop.java.controllers;

import org.springframework.web.bind.annotation.*;

import com.nearShop.java.dto.DeviceRegistrationDTO.DeviceRegistrationDTO;
import com.nearShop.java.services.CurrentUserService;
import com.nearShop.java.services.NotificationDeviceService;
import com.nearShop.java.services.NotificationService;

import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
private static final Logger log =
    LoggerFactory.getLogger(
        NotificationController.class
    );
    private final NotificationService service;

    private final NotificationDeviceService deviceService;

    private final CurrentUserService currentUserService;

    public NotificationController(
            NotificationService service,
            NotificationDeviceService deviceService,
            CurrentUserService currentUserService
    ) {
        this.service = service;
        this.deviceService = deviceService;
        this.currentUserService = currentUserService;
    }

    private Long userId(Authentication auth) {

        if (auth == null || !auth.isAuthenticated()) {
            throw new AccessDeniedException(
                "Authentication required"
            );
        }

        return currentUserService.getUserId(auth);
    }

    @PostMapping("/register-device")
public Map<String, Object> registerDevice(
        @RequestBody DeviceRegistrationDTO dto,
        Authentication auth
) {

    log.info(
        "NotificationController.registerDevice: IN"
    );

    try {

        Long currentUserId = userId(auth);

        log.info(
            "NotificationController.registerDevice: userId={} platform={}",
            currentUserId,
            dto.platform()
        );

        deviceService.registerDevice(
            currentUserId,
            dto
        );

        log.info(
            "NotificationController.registerDevice: SUCCESS"
        );

        return Map.of(
            "success", true,
            "message", "Device registered successfully"
        );

    } catch (RuntimeException e) {

        log.error(
            "NotificationController.registerDevice: FAILED",
            e
        );

        throw e;

    } finally {

        log.info(
            "NotificationController.registerDevice: OUT"
        );
    }
}
    @PostMapping("/unregister-device")
    public void unregisterDevice(
            @RequestBody Map<String, String> body,
            Authentication auth
    ) {

        deviceService.unregisterDevice(
            userId(auth),
            body.get("installationId")
        );
    }

    @GetMapping
    public List<Map<String, Object>> getNotifications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication auth
    ) {

        return service.getNotifications(
            userId(auth), page, size
        );
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(
            Authentication auth
    ) {

        return Map.of(
            "count",
            service.getUnreadCount(userId(auth))
        );
    }

    @PatchMapping("/{id}/read")
    public void markAsRead(
            @PathVariable Long id,
            Authentication auth
    ) {

        service.markAsRead(userId(auth), id);
    }

    @PatchMapping("/read-all")
    public void markAllAsRead(
            Authentication auth
    ) {

        service.markAllAsRead(userId(auth));
    }
}