package com.nearShop.java.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nearShop.java.dto.DeviceRegistrationDTO.DeviceRegistrationDTO;

@Service
public class NotificationDeviceService {

    private static final Logger log =
        LoggerFactory.getLogger(
            NotificationDeviceService.class
        );

    private final JdbcTemplate jdbc;

    public NotificationDeviceService(
            JdbcTemplate jdbc
    ) {
        this.jdbc = jdbc;
    }


    // ====================================================
    // REGISTER DEVICE
    // ====================================================

    @Transactional
    public void registerDevice(
            Long userId,
            DeviceRegistrationDTO dto
    ) {

        long start = System.currentTimeMillis();

        String stage = "VALIDATION";

        log.info(
            "registerDevice: IN | userId={}",
            userId
        );

        try {

            if (userId == null || dto == null) {

                throw new IllegalArgumentException(
                    "User ID or device data is missing"
                );
            }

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

            log.info(
                "registerDevice: Validation successful | userId={} platform={} tokenLength={}",
                userId,
                dto.platform(),
                dto.token().length()
            );


            // ============================================
            // DELETE OBSOLETE TOKEN REGISTRATION
            // ============================================

            stage = "DELETE_OLD_TOKEN";

            int deletedRows = jdbc.update("""
                DELETE FROM notification_devices
                WHERE fcm_token = ?
                  AND installation_id <> ?
                """,
                dto.token(),
                dto.installationId()
            );

            log.info(
                "registerDevice: Old registrations removed | rows={}",
                deletedRows
            );


            // ============================================
            // INSERT OR UPDATE DEVICE
            // ============================================

            stage = "UPSERT_DEVICE";

            int affectedRows = jdbc.update("""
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

            log.info(
                "registerDevice: SQL completed | affectedRows={} (commit pending)",
                affectedRows
            );


            // ============================================
            // VERIFY DEVICE REGISTRATION
            // ============================================

            stage = "VERIFY_DEVICE";

            Long deviceId = jdbc.queryForObject("""
                SELECT id
                FROM notification_devices
                WHERE user_id = ?
                  AND installation_id = ?
                  AND is_active = TRUE
                """,
                Long.class,
                userId,
                dto.installationId()
            );

            log.info(
                "registerDevice: SUCCESS | userId={} deviceId={} platform={} (commit pending)",
                userId,
                deviceId,
                dto.platform()
            );

        } catch (RuntimeException e) {

            log.error(
                "registerDevice: FAILED | userId={} stage={}",
                userId,
                stage,
                e
            );

            throw e;

        } finally {

            log.info(
                "registerDevice: OUT | userId={} executionTime={}ms",
                userId,
                System.currentTimeMillis() - start
            );
        }
    }


    // ====================================================
    // UNREGISTER DEVICE
    // ====================================================

    @Transactional
    public void unregisterDevice(
            Long userId,
            String installationId
    ) {

        log.info(
            "unregisterDevice: IN | userId={}",
            userId
        );

        try {

            int affectedRows = jdbc.update("""
                UPDATE notification_devices
                SET is_active = FALSE
                WHERE user_id = ?
                  AND installation_id = ?
                """,
                userId,
                installationId
            );

            log.info(
                "unregisterDevice: SUCCESS | affectedRows={}",
                affectedRows
            );

        } finally {

            log.info(
                "unregisterDevice: OUT | userId={}",
                userId
            );
        }
    }
}