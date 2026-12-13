package com.nearShop.java.utilities;

import com.google.firebase.messaging.*;
import com.nearShop.java.services.FirebasePushService;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class NotificationDeliveryWorker {

    private final JdbcTemplate jdbc;
    private final FirebasePushService pushService;

    public NotificationDeliveryWorker(
            JdbcTemplate jdbc,
            FirebasePushService pushService
    ) {
        this.jdbc = jdbc;
        this.pushService = pushService;
    }

    @Scheduled(fixedDelay = 2000)
    public void processNotifications() {

        List<Map<String, Object>> deliveries =
            jdbc.queryForList("""
                SELECT id
                FROM notification_deliveries
                WHERE status = 'PENDING'
                  AND attempts < 5
                  AND next_attempt_at <= NOW()
                ORDER BY id
                LIMIT 100
                """);

        for (Map<String, Object> delivery : deliveries) {

            Long id = ((Number) delivery.get("id"))
                .longValue();

            processDelivery(id);
        }

        // Close exhausted jobs after their lease expires.
        jdbc.update("""
            UPDATE notification_deliveries
            SET status = 'FAILED'
            WHERE status = 'PENDING'
              AND attempts >= 5
              AND next_attempt_at <= NOW()
            """);
    }

    private void processDelivery(Long id) {

        // Atomically claim a pending delivery.
        int claimed = jdbc.update("""
            UPDATE notification_deliveries
            SET attempts = attempts + 1,
                next_attempt_at =
                    DATE_ADD(NOW(), INTERVAL 5 MINUTE)
            WHERE id = ?
              AND status = 'PENDING'
              AND attempts < 5
              AND next_attempt_at <= NOW()
            """,
            id
        );

        if (claimed == 0) {
            return;
        }

        List<Map<String, Object>> rows =
            jdbc.queryForList("""
                SELECT
                    n.id AS notification_id,
                    n.type,
                    n.title,
                    n.redirect_url,
                    d.id AS device_id,
                    d.fcm_token
                FROM notification_deliveries nd

                JOIN notifications n
                  ON n.id = nd.notification_id

                JOIN notification_devices d
                  ON d.id = nd.device_id

                WHERE nd.id = ?
                  AND d.is_active = TRUE
                  AND d.user_id = n.user_id

                  AND n.created_at >
                    DATE_SUB(NOW(), INTERVAL 1 DAY)
                """,
                id
            );

        if (rows.isEmpty()) {

            jdbc.update("""
                UPDATE notification_deliveries
                SET status = 'SKIPPED'
                WHERE id = ?
                """, id);

            return;
        }

        Map<String, Object> row = rows.get(0);

        String token = (String) row.get("fcm_token");

        try {

            pushService.send(
                token,
                row.get("notification_id").toString(),
                (String) row.get("type"),
                (String) row.get("title"),

                // Keep sensitive information out of push alerts.
                "Open GetNearShop to view details.",

                (String) row.get("redirect_url")
            );

            jdbc.update("""
                UPDATE notification_deliveries
                SET status = 'SENT',
                    sent_at = NOW()
                WHERE id = ?
                """,
                id
            );

        } catch (FirebaseMessagingException e) {

            if (e.getMessagingErrorCode()
                    == MessagingErrorCode.UNREGISTERED) {

                jdbc.update("""
                    UPDATE notification_devices
                    SET is_active = FALSE
                    WHERE id = ?
                      AND fcm_token = ?
                    """,
                    row.get("device_id"),
                    token
                );

                jdbc.update("""
                    UPDATE notification_deliveries
                    SET status = 'FAILED',
                        error_message = 'UNREGISTERED'
                    WHERE id = ?
                    """, id);

            } else {

                jdbc.update("""
                    UPDATE notification_deliveries
                    SET error_message = ?,
                        status = CASE
                            WHEN attempts >= 5
                                THEN 'FAILED'
                            ELSE 'PENDING'
                        END,
                        next_attempt_at =
                            DATE_ADD(
                                NOW(),
                                INTERVAL 5 MINUTE
                            )
                    WHERE id = ?
                    """,
                    String.valueOf(
                        e.getMessagingErrorCode()
                    ),
                    id
                );
            }
        }
    }
}