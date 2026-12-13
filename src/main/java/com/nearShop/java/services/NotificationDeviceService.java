package com.nearShop.java.services;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nearShop.java.dto.DeviceRegistrationDTO.DeviceRegistrationDTO;

@Service
public class NotificationDeviceService {

    private final JdbcTemplate jdbc;

    public NotificationDeviceService(
            JdbcTemplate jdbc
    ) {
        this.jdbc = jdbc;
    }

    @Transactional
    public void registerDevice(
            Long userId,
            DeviceRegistrationDTO dto
    ) {

        if (dto.installationId() == null
                || dto.installationId().isBlank()
                || dto.installationId().length() > 100
                || dto.token() == null
                || dto.token().isBlank()
                || dto.token().length() > 512
                || !("ANDROID".equals(dto.platform())
                    || "WEB".equals(dto.platform()))) {

            throw new IllegalArgumentException(
                "Invalid notification device"
            );
        }

        // Remove an obsolete registration for the same token.
        jdbc.update("""
            DELETE FROM notification_devices
            WHERE fcm_token = ?
              AND installation_id <> ?
            """,
            dto.token(),
            dto.installationId()
        );

        jdbc.update("""
            INSERT INTO notification_devices
            (
                user_id,
                installation_id,
                fcm_token,
                platform,
                is_active
            )
            VALUES (?, ?, ?, ?, TRUE)

            ON DUPLICATE KEY UPDATE
                user_id = VALUES(user_id),
                fcm_token = VALUES(fcm_token),
                platform = VALUES(platform),
                is_active = TRUE,
                updated_at = CURRENT_TIMESTAMP
            """,
            userId,
            dto.installationId(),
            dto.token(),
            dto.platform()
        );
    }

    public void unregisterDevice(
            Long userId,
            String installationId
    ) {

        jdbc.update("""
            UPDATE notification_devices
            SET is_active = FALSE
            WHERE user_id = ?
              AND installation_id = ?
            """,
            userId,
            installationId
        );
    }
}