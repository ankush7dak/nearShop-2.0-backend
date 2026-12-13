package com.nearShop.java.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nearShop.java.enums.NotificationType;

import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    private static final Logger log =
            LoggerFactory.getLogger(NotificationService.class);

    private final JdbcTemplate jdbc;

    public NotificationService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ========================================================
    // CREATE NOTIFICATION
    // ========================================================

    @Transactional
    public Long createNotification(
            Long userId,
            Long shopId,
            NotificationType type,
            String title,
            String message,
            Long referenceId,
            String redirectUrl,
            String eventKey
    ) {

        long start = System.currentTimeMillis();

        String stage = "VALIDATION";
        Long notificationId = null;

        log.info(
                "createNotification: IN | userId={} shopId={} type={} referenceId={}",
                userId, shopId, type, referenceId
        );

        try {

            if (userId == null) {
                throw new IllegalArgumentException(
                        "Notification userId cannot be null"
                );
            }

            if (type == null) {
                throw new IllegalArgumentException(
                        "Notification type cannot be null"
                );
            }

            if (eventKey == null || eventKey.isBlank()) {
                throw new IllegalArgumentException(
                        "Event key cannot be empty"
                );
            }

            if (title == null || message == null) {
                throw new IllegalArgumentException(
                        "Notification title and message cannot be null"
                );
            }

            // ================================================
            // STEP 1: INSERT NOTIFICATION
            // ================================================

            stage = "INSERT_NOTIFICATION";

            log.info(
                    "createNotification: inserting notification | userId={} type={}",
                    userId, type
            );

            int affectedRows = jdbc.update("""
                INSERT INTO notifications
                (
                    user_id,
                    shop_id,
                    type,
                    title,
                    message,
                    reference_id,
                    redirect_url,
                    event_key
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)

                ON DUPLICATE KEY UPDATE
                    id = notifications.id
                """,
                userId,
                shopId,
                type.name(),
                title,
                message,
                referenceId,
                redirectUrl,
                eventKey
            );

            log.info(
                    "createNotification: insert completed | affectedRows={} (commit pending)",
                    affectedRows
            );

            // ================================================
            // STEP 2: FETCH NOTIFICATION ID
            // ================================================

            stage = "FETCH_NOTIFICATION_ID";

            log.debug(
                    "createNotification: fetching notification ID | userId={}",
                    userId
            );

            notificationId = jdbc.queryForObject("""
                SELECT id
                FROM notifications
                WHERE user_id = ?
                  AND event_key = ?
                """,
                Long.class,
                userId,
                eventKey
            );

            if (notificationId == null) {
                throw new IllegalStateException(
                        "Notification ID could not be retrieved"
                );
            }

            log.info(
                    "createNotification: notification ID fetched | notificationId={}",
                    notificationId
            );

            // ================================================
            // STEP 3: CHECK ACTIVE DEVICES
            // ================================================

            stage = "CHECK_ACTIVE_DEVICES";

            log.info(
                    "createNotification: checking active devices | userId={}",
                    userId
            );

            Long activeDevices = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM notification_devices
                WHERE user_id = ?
                  AND is_active = TRUE
                """,
                Long.class,
                userId
            );

            log.info(
                    "createNotification: active devices found | userId={} count={}",
                    userId, activeDevices
            );

            if (activeDevices == null || activeDevices == 0) {

                log.warn(
                        "createNotification: no active devices | userId={} notificationId={}",
                        userId, notificationId
                );

                return notificationId;
            }

            // ================================================
            // STEP 4: QUEUE PUSH NOTIFICATIONS
            // ================================================

            stage = "INSERT_NOTIFICATION_DELIVERIES";

            log.info(
                    "createNotification: queuing push deliveries | notificationId={}",
                    notificationId
            );

            int deliveryRows = jdbc.update("""
                INSERT INTO notification_deliveries
                (
                    notification_id,
                    device_id,
                    status
                )
                SELECT ?, d.id, 'PENDING'
                FROM notification_devices d
                WHERE d.user_id = ?
                  AND d.is_active = TRUE

                ON DUPLICATE KEY UPDATE
                    id = notification_deliveries.id
                """,
                notificationId,
                userId
            );

            log.info(
                    "createNotification: delivery SQL completed | notificationId={} affectedRows={}",
                    notificationId, deliveryRows
            );

            log.info(
                    "createNotification: SUCCESS | notificationId={} userId={} (commit pending)",
                    notificationId, userId
            );

            return notificationId;

        } catch (RuntimeException e) {

            log.error(
                    "createNotification: FAILED | stage={} userId={} shopId={} notificationId={}",
                    stage,
                    userId,
                    shopId,
                    notificationId,
                    e
            );

            throw e;

        } finally {

            log.info(
                    "createNotification: OUT | userId={} notificationId={} executionTime={}ms",
                    userId,
                    notificationId,
                    System.currentTimeMillis() - start
            );
        }
    }

    // ========================================================
    // GET NOTIFICATIONS
    // ========================================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getNotifications(
            Long userId,
            int page,
            int size
    ) {

        long start = System.currentTimeMillis();

        log.info(
                "getNotifications: IN | userId={} page={} size={}",
                userId, page, size
        );

        try {

            page = Math.max(0, page);
            size = Math.min(Math.max(size, 1), 100);

            long offset = (long) page * size;

            log.debug(
                    "getNotifications: fetching data | userId={} limit={} offset={}",
                    userId, size, offset
            );

            List<Map<String, Object>> notifications =
                    jdbc.queryForList("""
                        SELECT
                            id,
                            shop_id AS shopId,
                            type,
                            title,
                            message,
                            reference_id AS referenceId,
                            redirect_url AS redirectUrl,
                            is_read AS isRead,
                            created_at AS createdAt
                        FROM notifications
                        WHERE user_id = ?
                        ORDER BY created_at DESC, id DESC
                        LIMIT ? OFFSET ?
                        """,
                        userId,
                        size,
                        offset
                    );

            log.info(
                    "getNotifications: SUCCESS | userId={} count={}",
                    userId, notifications.size()
            );

            return notifications;

        } catch (RuntimeException e) {

            log.error(
                    "getNotifications: FAILED | userId={}",
                    userId, e
            );

            throw e;

        } finally {

            log.info(
                    "getNotifications: OUT | userId={} executionTime={}ms",
                    userId,
                    System.currentTimeMillis() - start
            );
        }
    }

    // ========================================================
    // GET UNREAD COUNT
    // ========================================================

    @Transactional(readOnly = true)
    public Long getUnreadCount(Long userId) {

        long start = System.currentTimeMillis();

        log.info(
                "getUnreadCount: IN | userId={}",
                userId
        );

        try {

            Long count = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM notifications
                WHERE user_id = ?
                  AND is_read = FALSE
                """,
                Long.class,
                userId
            );

            count = count == null ? 0L : count;

            log.info(
                    "getUnreadCount: SUCCESS | userId={} count={}",
                    userId, count
            );

            return count;

        } catch (RuntimeException e) {

            log.error(
                    "getUnreadCount: FAILED | userId={}",
                    userId, e
            );

            throw e;

        } finally {

            log.info(
                    "getUnreadCount: OUT | userId={} executionTime={}ms",
                    userId,
                    System.currentTimeMillis() - start
            );
        }
    }

    // ========================================================
    // MARK SINGLE NOTIFICATION AS READ
    // ========================================================

    @Transactional
    public void markAsRead(
            Long userId,
            Long notificationId
    ) {

        long start = System.currentTimeMillis();

        log.info(
                "markAsRead: IN | userId={} notificationId={}",
                userId, notificationId
        );

        try {

            int updatedRows = jdbc.update("""
                UPDATE notifications
                SET is_read = TRUE,
                    read_at = CURRENT_TIMESTAMP
                WHERE id = ?
                  AND user_id = ?
                  AND is_read = FALSE
                """,
                notificationId,
                userId
            );

            if (updatedRows == 0) {

                log.debug(
                        "markAsRead: no unread matching notification | userId={} notificationId={}",
                        userId, notificationId
                );

            } else {

                log.info(
                        "markAsRead: SUCCESS | notificationId={} updatedRows={} (commit pending)",
                        notificationId, updatedRows
                );
            }

        } catch (RuntimeException e) {

            log.error(
                    "markAsRead: FAILED | userId={} notificationId={}",
                    userId,
                    notificationId,
                    e
            );

            throw e;

        } finally {

            log.info(
                    "markAsRead: OUT | userId={} notificationId={} executionTime={}ms",
                    userId,
                    notificationId,
                    System.currentTimeMillis() - start
            );
        }
    }

    // ========================================================
    // MARK ALL NOTIFICATIONS AS READ
    // ========================================================

    @Transactional
    public void markAllAsRead(Long userId) {

        long start = System.currentTimeMillis();

        log.info(
                "markAllAsRead: IN | userId={}",
                userId
        );

        try {

            int updatedRows = jdbc.update("""
                UPDATE notifications
                SET is_read = TRUE,
                    read_at = CURRENT_TIMESTAMP
                WHERE user_id = ?
                  AND is_read = FALSE
                """,
                userId
            );

            log.info(
                    "markAllAsRead: SUCCESS | userId={} updatedRows={} (commit pending)",
                    userId, updatedRows
            );

        } catch (RuntimeException e) {

            log.error(
                    "markAllAsRead: FAILED | userId={}",
                    userId, e
            );

            throw e;

        } finally {

            log.info(
                    "markAllAsRead: OUT | userId={} executionTime={}ms",
                    userId,
                    System.currentTimeMillis() - start
            );
        }
    }
}