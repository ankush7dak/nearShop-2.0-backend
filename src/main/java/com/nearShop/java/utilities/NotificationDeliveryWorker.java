// package com.nearShop.java.utilities;

// import com.google.firebase.messaging.*;
// import com.nearShop.java.services.FirebasePushService;

// import org.springframework.jdbc.core.JdbcTemplate;
// import org.springframework.scheduling.annotation.Scheduled;
// import org.springframework.stereotype.Component;

// import java.util.List;
// import java.util.Map;

// @Component
// public class NotificationDeliveryWorker {

//     private final JdbcTemplate jdbc;
//     private final FirebasePushService pushService;

//     public NotificationDeliveryWorker(
//             JdbcTemplate jdbc,
//             FirebasePushService pushService
//     ) {
//         this.jdbc = jdbc;
//         this.pushService = pushService;
//     }

//     @Scheduled(fixedDelay = 2000)
//     public void processNotifications() {

//         List<Map<String, Object>> deliveries =
//             jdbc.queryForList("""
//                 SELECT id
//                 FROM notification_deliveries
//                 WHERE status = 'PENDING'
//                   AND attempts < 5
//                   AND next_attempt_at <= NOW()
//                 ORDER BY id
//                 LIMIT 100
//                 """);

//         for (Map<String, Object> delivery : deliveries) {

//             Long id = ((Number) delivery.get("id"))
//                 .longValue();

//             processDelivery(id);
//         }

//         // Close exhausted jobs after their lease expires.
//         jdbc.update("""
//             UPDATE notification_deliveries
//             SET status = 'FAILED'
//             WHERE status = 'PENDING'
//               AND attempts >= 5
//               AND next_attempt_at <= NOW()
//             """);
//     }

//     private void processDelivery(Long id) {

//         // Atomically claim a pending delivery.
//         int claimed = jdbc.update("""
//             UPDATE notification_deliveries
//             SET attempts = attempts + 1,
//                 next_attempt_at =
//                     DATE_ADD(NOW(), INTERVAL 5 MINUTE)
//             WHERE id = ?
//               AND status = 'PENDING'
//               AND attempts < 5
//               AND next_attempt_at <= NOW()
//             """,
//             id
//         );

//         if (claimed == 0) {
//             return;
//         }

//         List<Map<String, Object>> rows =
//             jdbc.queryForList("""
//                 SELECT
//                     n.id AS notification_id,
//                     n.type,
//                     n.title,
//                     n.redirect_url,
//                     d.id AS device_id,
//                     d.fcm_token
//                 FROM notification_deliveries nd

//                 JOIN notifications n
//                   ON n.id = nd.notification_id

//                 JOIN notification_devices d
//                   ON d.id = nd.device_id

//                 WHERE nd.id = ?
//                   AND d.is_active = TRUE
//                   AND d.user_id = n.user_id

//                   AND n.created_at >
//                     DATE_SUB(NOW(), INTERVAL 1 DAY)
//                 """,
//                 id
//             );

//         if (rows.isEmpty()) {

//             jdbc.update("""
//                 UPDATE notification_deliveries
//                 SET status = 'SKIPPED'
//                 WHERE id = ?
//                 """, id);

//             return;
//         }

//         Map<String, Object> row = rows.get(0);

//         String token = (String) row.get("fcm_token");

//         try {

//             pushService.send(
//                 token,
//                 row.get("notification_id").toString(),
//                 (String) row.get("type"),
//                 (String) row.get("title"),

//                 // Keep sensitive information out of push alerts.
//                 "Open GetNearShop to view details.",

//                 (String) row.get("redirect_url")
//             );

//             jdbc.update("""
//                 UPDATE notification_deliveries
//                 SET status = 'SENT',
//                     sent_at = NOW()
//                 WHERE id = ?
//                 """,
//                 id
//             );

//         } catch (FirebaseMessagingException e) {

//             if (e.getMessagingErrorCode()
//                     == MessagingErrorCode.UNREGISTERED) {

//                 jdbc.update("""
//                     UPDATE notification_devices
//                     SET is_active = FALSE
//                     WHERE id = ?
//                       AND fcm_token = ?
//                     """,
//                     row.get("device_id"),
//                     token
//                 );

//                 jdbc.update("""
//                     UPDATE notification_deliveries
//                     SET status = 'FAILED',
//                         error_message = 'UNREGISTERED'
//                     WHERE id = ?
//                     """, id);

//             } else {

//                 jdbc.update("""
//                     UPDATE notification_deliveries
//                     SET error_message = ?,
//                         status = CASE
//                             WHEN attempts >= 5
//                                 THEN 'FAILED'
//                             ELSE 'PENDING'
//                         END,
//                         next_attempt_at =
//                             DATE_ADD(
//                                 NOW(),
//                                 INTERVAL 5 MINUTE
//                             )
//                     WHERE id = ?
//                     """,
//                     String.valueOf(
//                         e.getMessagingErrorCode()
//                     ),
//                     id
//                 );
//             }
//         }
//     }
// }

package com.nearShop.java.utilities;

import com.google.firebase.messaging.*;
import com.nearShop.java.services.FirebasePushService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class NotificationDeliveryWorker {

    private static final Logger log =
            LoggerFactory.getLogger(
                    NotificationDeliveryWorker.class
            );

    private final JdbcTemplate jdbc;

    private final FirebasePushService pushService;

    private static final int MAX_ATTEMPTS = 5;


    public NotificationDeliveryWorker(
            JdbcTemplate jdbc,
            FirebasePushService pushService
    ) {

        this.jdbc = jdbc;
        this.pushService = pushService;

    }


    // =====================================================
    // PROCESS PENDING NOTIFICATIONS
    // =====================================================

    @Scheduled(fixedDelay = 2000)
    public void processNotifications() {

        try {

            List<Map<String, Object>> deliveries =
                    jdbc.queryForList("""
                        SELECT id, attempts
                        FROM notification_deliveries
                        WHERE status = 'PENDING'
                          AND attempts < 5
                          AND next_attempt_at <= NOW()
                        ORDER BY id
                        LIMIT 100
                        """);

            if (!deliveries.isEmpty()) {

                log.info(
                        "NotificationDeliveryWorker: IN | pending={}",
                        deliveries.size()
                );

            }

            for (Map<String, Object> delivery : deliveries) {

                Long id = ((Number) delivery.get("id"))
                        .longValue();

                int previousAttempts =
                        ((Number) delivery.get("attempts"))
                                .intValue();

                try {

                    processDelivery(id, previousAttempts);

                } catch (RuntimeException e) {

                    log.error(
                            "Delivery processing failed | deliveryId={}",
                            id,
                            e
                    );

                }

            }

            // Close exhausted deliveries after lease expiry.

            jdbc.update("""
                UPDATE notification_deliveries
                SET status = 'FAILED'
                WHERE status = 'PENDING'
                  AND attempts >= 5
                  AND next_attempt_at <= NOW()
                """);

            if (!deliveries.isEmpty()) {

                log.info(
                        "NotificationDeliveryWorker: OUT | processed={}",
                        deliveries.size()
                );

            }

        } catch (Exception e) {

            log.error(
                    "NotificationDeliveryWorker: FAILED",
                    e
            );

        }

    }


    // =====================================================
    // PROCESS INDIVIDUAL DELIVERY
    // =====================================================

    private void processDelivery(
            Long id,
            int previousAttempts
    ) {

        long startTime = System.currentTimeMillis();

        log.info(
                "processDelivery: IN | deliveryId={}",
                id
        );


        // =================================================
        // ATOMICALLY CLAIM DELIVERY
        // =================================================

        int claimed = jdbc.update("""
            UPDATE notification_deliveries
            SET attempts = attempts + 1,
                next_attempt_at =
                    DATE_ADD(NOW(), INTERVAL 5 MINUTE)
            WHERE id = ?
              AND status = 'PENDING'
              AND attempts = ?
              AND attempts < 5
              AND next_attempt_at <= NOW()
            """,
            id,
            previousAttempts
        );

        if (claimed == 0) {

            log.debug(
                    "Delivery already claimed | deliveryId={}",
                    id
            );

            return;

        }

        int currentAttempt = previousAttempts + 1;

        try {

            // =============================================
            // FETCH NOTIFICATION AND DEVICE DETAILS
            // =============================================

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
                          AND nd.attempts = ?
                          AND nd.status = 'PENDING'

                          AND d.is_active = TRUE
                          AND d.user_id = n.user_id

                          AND n.created_at >
                            DATE_SUB(NOW(), INTERVAL 1 DAY)
                        """,
                        id,
                        currentAttempt
                    );


            // =============================================
            // INVALID OR EXPIRED DELIVERY
            // =============================================

            if (rows.isEmpty()) {

                jdbc.update("""
                    UPDATE notification_deliveries
                    SET status = 'SKIPPED',
                        error_message =
                            'Inactive device or expired notification'
                    WHERE id = ?
                      AND attempts = ?
                      AND status = 'PENDING'
                    """,
                    id,
                    currentAttempt
                );

                log.warn(
                        "Delivery skipped | deliveryId={}",
                        id
                );

                return;

            }

            Map<String, Object> row = rows.get(0);

            String token = (String) row.get("fcm_token");

            Long deviceId =
                    ((Number) row.get("device_id"))
                            .longValue();

            String notificationId =
                    row.get("notification_id").toString();

            String type =
                    (String) row.get("type");

            String title =
                    (String) row.get("title");

            String redirectUrl =
                    (String) row.get("redirect_url");


            // =============================================
            // VALIDATE FCM TOKEN
            // =============================================

            if (token == null || token.isBlank()) {

                markFailed(
                        id,
                        currentAttempt,
                        "FCM token is missing"
                );

                return;

            }


            // =============================================
            // NOTIFICATION BODY
            // =============================================

            String body = getNotificationBody(type);


            log.info(
                    "Sending push | deliveryId={} "
                    + "notificationId={} type={} "
                    + "deviceId={} channelId={}",
                    id,
                    notificationId,
                    type,
                    deviceId,
                    pushService.getChannelId(type)
            );


            // =============================================
            // SEND ANDROID + WEB PUSH NOTIFICATION
            // =============================================

            try {

                String firebaseMessageId =
                        pushService.send(
                                token,
                                notificationId,
                                type,
                                title,
                                body,
                                redirectUrl
                        );


                // =========================================
                // MARK DELIVERY AS SENT
                // =========================================

                int updated = jdbc.update("""
                    UPDATE notification_deliveries
                    SET status = 'SENT',
                        sent_at = NOW(),
                        error_message = NULL
                    WHERE id = ?
                      AND attempts = ?
                      AND status = 'PENDING'
                    """,
                    id,
                    currentAttempt
                );

                log.info(
                        "Push accepted by Firebase | deliveryId={} "
                        + "notificationId={} firebaseMessageId={} "
                        + "statusUpdated={}",
                        id,
                        notificationId,
                        firebaseMessageId,
                        updated > 0
                );

            } catch (FirebaseMessagingException e) {

                handleFirebaseException(
                        id,
                        currentAttempt,
                        deviceId,
                        token,
                        e
                );

            }

        } catch (RuntimeException e) {

            log.error(
                    "Unexpected delivery error | deliveryId={}",
                    id,
                    e
            );

            scheduleRetry(
                    id,
                    currentAttempt,
                    "INTERNAL_DELIVERY_ERROR"
            );

        } finally {

            log.info(
                    "processDelivery: OUT | deliveryId={} "
                    + "executionTime={}ms",
                    id,
                    System.currentTimeMillis() - startTime
            );

        }

    }


    // =====================================================
    // HANDLE FIREBASE EXCEPTIONS
    // =====================================================

    private void handleFirebaseException(
            Long deliveryId,
            int currentAttempt,
            Long deviceId,
            String token,
            FirebaseMessagingException e
    ) {

        MessagingErrorCode errorCode =
                e.getMessagingErrorCode();

        log.error(
                "Firebase push failed | deliveryId={} "
                + "deviceId={} errorCode={} message={}",
                deliveryId,
                deviceId,
                errorCode,
                e.getMessage()
        );


        // =============================================
        // EXPIRED OR UNREGISTERED DEVICE TOKEN
        // =============================================

        if (errorCode == MessagingErrorCode.UNREGISTERED) {

            jdbc.update("""
                UPDATE notification_devices
                SET is_active = FALSE
                WHERE id = ?
                  AND fcm_token = ?
                """,
                deviceId,
                token
            );

            markFailed(
                    deliveryId,
                    currentAttempt,
                    "UNREGISTERED"
            );

            log.warn(
                    "FCM device deactivated | deviceId={}",
                    deviceId
            );

            return;

        }


        // =============================================
        // INVALID MESSAGE OR FIREBASE PROJECT MISMATCH
        // =============================================

        if (
                errorCode == MessagingErrorCode.INVALID_ARGUMENT
                ||
                errorCode == MessagingErrorCode.SENDER_ID_MISMATCH
        ) {

            markFailed(
                    deliveryId,
                    currentAttempt,
                    errorCode.name()
            );

            return;

        }


        // =============================================
        // TEMPORARY FIREBASE ERROR
        // =============================================

        scheduleRetry(
                deliveryId,
                currentAttempt,
                errorCode == null
                        ? "UNKNOWN_FIREBASE_ERROR"
                        : errorCode.name()
        );

    }


    // =====================================================
    // RETRY FAILED NOTIFICATION
    // =====================================================

    private void scheduleRetry(
            Long deliveryId,
            int currentAttempt,
            String errorMessage
    ) {

        if (currentAttempt >= MAX_ATTEMPTS) {

            markFailed(
                    deliveryId,
                    currentAttempt,
                    errorMessage
            );

            return;

        }

        jdbc.update("""
            UPDATE notification_deliveries
            SET status = 'PENDING',
                error_message = ?,
                next_attempt_at =
                    DATE_ADD(NOW(), INTERVAL 5 MINUTE)
            WHERE id = ?
              AND attempts = ?
              AND status = 'PENDING'
            """,
            errorMessage,
            deliveryId,
            currentAttempt
        );

        log.warn(
                "Notification retry scheduled | deliveryId={} "
                + "attempt={} error={}",
                deliveryId,
                currentAttempt,
                errorMessage
        );

    }


    // =====================================================
    // MARK NOTIFICATION AS FAILED
    // =====================================================

    private void markFailed(
            Long deliveryId,
            int currentAttempt,
            String errorMessage
    ) {

        jdbc.update("""
            UPDATE notification_deliveries
            SET status = 'FAILED',
                error_message = ?
            WHERE id = ?
              AND attempts = ?
              AND status = 'PENDING'
            """,
            errorMessage,
            deliveryId,
            currentAttempt
        );

        log.error(
                "Notification delivery failed permanently | "
                + "deliveryId={} error={}",
                deliveryId,
                errorMessage
        );

    }


    // =====================================================
    // PRIVACY-FRIENDLY NOTIFICATION BODY
    // =====================================================

    private String getNotificationBody(String type) {

        return switch (type == null ? "" : type) {

            case "NEW_ORDER",
                 "ORDER_PLACED" ->

                    "You have received a new order. "
                    + "Open GetNearShop to view details.";

            case "ORDER_REMINDER" ->

                    "You have a pending order. "
                    + "Open GetNearShop to view details.";

            case "ORDER_ACCEPTED" ->

                    "Your order has been accepted.";

            case "ORDER_REJECTED" ->

                    "Your order has been rejected. "
                    + "Open GetNearShop for details.";

            case "ORDER_CANCELLED" ->

                    "Your order has been cancelled.";

            case "PROCESSING" ->

                    "Your order is being prepared.";

            case "OUT_FOR_DELIVERY" ->

                    "Your order is out for delivery.";

            case "ORDER_DELIVERED" ->

                    "Your order has been delivered.";

            case "STATUS_UPDATED" ->

                    "Your order status has been updated.";

            case "CUSTOMER_JOINED" ->

                    "A new customer has connected "
                    + "with your shop.";

            case "SHOP_REOPENED" ->

                    "A shop is now open.";

            default ->

                    "Open GetNearShop to view details.";

        };

    }

}