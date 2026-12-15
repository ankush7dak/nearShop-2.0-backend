// package com.nearShop.java.services;

// import com.google.firebase.messaging.*;

// import org.springframework.beans.factory.annotation.Value;
// import org.springframework.stereotype.Service;
// import com.google.firebase.messaging.AndroidConfig;
// import com.google.firebase.messaging.AndroidNotification;
// import com.google.firebase.messaging.FirebaseMessaging;
// import com.google.firebase.messaging.FirebaseMessagingException;
// import com.google.firebase.messaging.Message;
// import com.google.firebase.messaging.Notification;

// @Service
// public class FirebasePushService {

//     private final FirebaseMessaging messaging;

//     @Value("${app.website-url}")
//     private String websiteUrl;

//     public FirebasePushService(
//             FirebaseMessaging messaging) {
//         this.messaging = messaging;
//     }

//     public String getChannelId(String type) {

//         return switch (type) {

//             case "NEW_ORDER", "ORDER_REMINDER" -> "new_orders_v1";

//             case "ORDER_ACCEPTED",
//                     "ORDER_DELIVERED",
//                     "SHOP_APPROVED" ->
//                 "success_v1";

//             case "ORDER_REJECTED",
//                     "ORDER_CANCELLED",
//                     "LOW_STOCK",
//                     "SHOP_REJECTED" ->
//                 "warning_v1";

//             case "NEW_CUSTOMER", "ADDED_TO_SHOP" -> "customers_v1";

//             default -> "general_v1";
//         };
//     }

//     public String send(
//             String token,
//             String notificationId,
//             String type,
//             String title,
//             String body,
//             String redirectUrl) throws FirebaseMessagingException {

//         String channelId = getChannelId(type);

//         String route = redirectUrl == null
//                 ? "/"
//                 : redirectUrl;

//         if (!route.startsWith("/")
//                 || route.startsWith("//")
//                 || route.contains("\\")) {
//             route = "/";
//         }

//         boolean urgent = "NEW_ORDER".equals(type)
//                 || "ORDER_REMINDER".equals(type);

//         Message message = Message.builder()

//                 .setToken(token)

//                 .setNotification(
//                         Notification.builder()
//                                 .setTitle(title)
//                                 .setBody(body)
//                                 .build())

//                 // Android notification configuration

//                 .setAndroidConfig(
//                         AndroidConfig.builder()

//                                 .setPriority(
//                                         urgent
//                                                 ? AndroidConfig.Priority.HIGH
//                                                 : AndroidConfig.Priority.NORMAL)

//                                 .setTtl(
//                                         urgent
//                                                 ? 600_000L
//                                                 : 86_400_000L)

//                                 .setNotification(
//                                         AndroidNotification.builder()
//                                                 .setChannelId(channelId)
//                                                 .setTag(notificationId)
//                                                 .setVisibility(
//                                                         AndroidNotification.Visibility.PRIVATE)
//                                                 .build())

//                                 .build())

//                 // Website notification configuration

//                 .setWebpushConfig(
//                         WebpushConfig.builder()

//                                 .putHeader(
//                                         "TTL",
//                                         urgent ? "600" : "86400")

//                                 .setNotification(
//                                         WebpushNotification.builder()
//                                                 .setTitle(title)
//                                                 .setBody(body)
//                                                 .setTag(notificationId)
//                                                 .build())

//                                 .setFcmOptions(
//                                         WebpushFcmOptions.withLink(
//                                                 websiteUrl + route))

//                                 .build())

//                 // Common data for both platforms

//                 .putData("notificationId", notificationId)
//                 .putData("type", type)
//                 .putData("channelId", channelId)
//                 .putData("redirectUrl", route)

//                 .build();

//         return messaging.send(message);
//     }

//     public String sendAndroidNotification(
//             String token,
//             Long notificationId,
//             String type,
//             String title,
//             String message,
//             String redirectUrl) throws FirebaseMessagingException {

//         String channelId = switch (type) {

//             case "ORDER_PLACED" ->
//                 "new_orders_v1";

//             case "ORDER_ACCEPTED",
//                     "ORDER_REJECTED",
//                     "STATUS_UPDATED" ->
//                 "order_updates_v1";

//             default ->
//                 "general_notifications_v1";
//         };

//         AndroidNotification androidNotification = AndroidNotification.builder()
//                 .setTitle(title)
//                 .setBody(message)
//                 .setChannelId(channelId)
//                 .setSound("default")
//                 .setColor("#16A34A")
//                 .setNotificationPriority(
//                         AndroidNotification.Priority.HIGH)
//                 .build();

//         AndroidConfig androidConfig = AndroidConfig.builder()
//                 .setPriority(AndroidConfig.Priority.HIGH)
//                 .setNotification(androidNotification)
//                 .build();

//         Message firebaseMessage = Message.builder()
//                 .setToken(token)

//                 .setNotification(
//                         Notification.builder()
//                                 .setTitle(title)
//                                 .setBody(message)
//                                 .build())

//                 .setAndroidConfig(androidConfig)

//                 .putData(
//                         "notificationId",
//                         String.valueOf(notificationId))

//                 .putData("type", type)

//                 .putData(
//                         "redirectUrl",
//                         redirectUrl == null ? "" : redirectUrl)

//                 .build();

//         return messaging.send(firebaseMessage);
//     }
// }

// // package com.nearShop.java.services;

// // import com.google.firebase.messaging.*;

// // import org.slf4j.Logger;
// // import org.slf4j.LoggerFactory;

// // import org.springframework.beans.factory.annotation.Value;
// // import org.springframework.stereotype.Service;

// // @Service
// // public class FirebasePushService {

// // private static final Logger log =
// // LoggerFactory.getLogger(FirebasePushService.class);

// // private final FirebaseMessaging messaging;

// // @Value("${app.website-url}")
// // private String websiteUrl;

// // public FirebasePushService(
// // FirebaseMessaging messaging
// // ) {
// // this.messaging = messaging;
// // }

// // public String getChannelId(String type) {

// // return switch (type == null ? "" : type) {

// // case "NEW_ORDER",
// // "ORDER_PLACED",
// // "ORDER_REMINDER"
// // -> "new_orders_v1";

// // case "ORDER_ACCEPTED",
// // "ORDER_DELIVERED",
// // "SHOP_APPROVED"
// // -> "success_v1";

// // case "ORDER_REJECTED",
// // "ORDER_CANCELLED",
// // "LOW_STOCK",
// // "SHOP_REJECTED"
// // -> "warning_v1";

// // case "NEW_CUSTOMER",
// // "CUSTOMER_JOINED",
// // "ADDED_TO_SHOP"
// // -> "customers_v1";

// // default -> "general_v1";
// // };
// // }

// // public String send(
// // String token,
// // String notificationId,
// // String type,
// // String title,
// // String body,
// // String redirectUrl
// // ) throws FirebaseMessagingException {

// // long start = System.currentTimeMillis();

// // log.info(
// // "FirebasePushService.send: IN | notificationId={} type={}",
// // notificationId,
// // type
// // );

// // try {

// // String safeType = type == null ? "" : type;

// // String channelId = getChannelId(safeType);

// // String route = redirectUrl == null
// // ? "/"
// // : redirectUrl;

// // if (!route.startsWith("/")
// // || route.startsWith("//")
// // || route.contains("\\")) {

// // route = "/";
// // }

// // boolean urgent =
// // "NEW_ORDER".equals(safeType)
// // || "ORDER_PLACED".equals(safeType)
// // || "ORDER_REMINDER".equals(safeType);

// // log.info(
// // "Preparing Firebase message | notificationId={} channelId={} urgent={}",
// // notificationId,
// // channelId,
// // urgent
// // );

// // Message message = Message.builder()

// // .setToken(token)

// // .setNotification(
// // Notification.builder()
// // .setTitle(title)
// // .setBody(body)
// // .build()
// // )

// // // ANDROID CONFIGURATION

// // .setAndroidConfig(
// // AndroidConfig.builder()

// // .setPriority(
// // urgent
// // ? AndroidConfig.Priority.HIGH
// // : AndroidConfig.Priority.NORMAL
// // )

// // .setTtl(
// // urgent
// // ? 600_000L
// // : 86_400_000L
// // )

// // .setNotification(
// // AndroidNotification.builder()

// // .setTitle(title)

// // .setBody(body)

// // .setChannelId(channelId)

// // .setTag(notificationId)

// // .setDefaultSound(true)

// // .setDefaultVibrateTimings(true)

// // // .setNotificationPriority(
// // // AndroidNotification.Priority.HIGH
// // // )

// // .setVisibility(
// // AndroidNotification
// // .Visibility.PRIVATE
// // )

// // .build()
// // )

// // .build()
// // )

// // // WEBSITE CONFIGURATION

// // .setWebpushConfig(
// // WebpushConfig.builder()

// // .putHeader(
// // "TTL",
// // urgent ? "600" : "86400"
// // )

// // .setNotification(
// // WebpushNotification.builder()
// // .setTitle(title)
// // .setBody(body)
// // .setTag(notificationId)
// // .build()
// // )

// // .setFcmOptions(
// // WebpushFcmOptions.withLink(
// // websiteUrl + route
// // )
// // )

// // .build()
// // )

// // // COMMON DATA

// // .putData(
// // "notificationId",
// // notificationId
// // )

// // .putData("type", safeType)

// // .putData("channelId", channelId)

// // .putData("redirectUrl", route)

// // .build();

// // String firebaseMessageId =
// // messaging.send(message);

// // log.info(
// // "FirebasePushService.send: SUCCESS | notificationId={} channelId={}
// // firebaseMessageId={}",
// // notificationId,
// // channelId,
// // firebaseMessageId
// // );

// // return firebaseMessageId;

// // } catch (FirebaseMessagingException e) {

// // log.error(
// // "FirebasePushService.send: FAILED | notificationId={} errorCode={}
// // message={}",
// // notificationId,
// // e.getMessagingErrorCode(),
// // e.getMessage(),
// // e
// // );

// // throw e;

// // } catch (RuntimeException e) {

// // log.error(
// // "FirebasePushService.send: FAILED | notificationId={}",
// // notificationId,
// // e
// // );

// // throw e;

// // } finally {

// // log.info(
// // "FirebasePushService.send: OUT | notificationId={} executionTime={}ms",
// // notificationId,
// // System.currentTimeMillis() - start
// // );
// // }
// // }
// // }

package com.nearShop.java.services;

import com.google.firebase.messaging.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class FirebasePushService {

    private static final Logger log =
            LoggerFactory.getLogger(FirebasePushService.class);

    private final FirebaseMessaging messaging;

    @Value("${app.website-url}")
    private String websiteUrl;

    public FirebasePushService(FirebaseMessaging messaging) {
        this.messaging = messaging;
    }

    // =====================================================
    // ANDROID NOTIFICATION CHANNEL
    // =====================================================

    public String getChannelId(String type) {

    return switch (type == null ? "" : type) {

        case "NEW_ORDER",
             "ORDER_PLACED",
             "ORDER_REMINDER"
                -> "new_orders_v1";

        case "ORDER_ACCEPTED",
             "ORDER_DELIVERED",
             "SHOP_APPROVED"
                -> "success_v1";

        case "ORDER_REJECTED",
             "ORDER_CANCELLED",
             "LOW_STOCK",
             "SHOP_REJECTED"
                -> "warning_v1";

        case "NEW_CUSTOMER",
             "CUSTOMER_JOINED",
             "ADDED_TO_SHOP"
                -> "customers_v1";

        default -> "general_v1";
    };
}

    // =====================================================
    // NOTIFICATION SOUND
    // =====================================================

   private String getSound(String channelId) {

    return switch (channelId) {

        case "new_orders_v1" -> "new_order";

        case "success_v1" -> "success";

        case "warning_v1" -> "warning";

        case "customers_v1" -> "customer";

        default -> "general";
    };
}
    // =====================================================
    // VALIDATE REDIRECT URL
    // =====================================================

    private String getSafeRoute(String redirectUrl) {

        if (redirectUrl == null
                || !redirectUrl.startsWith("/")
                || redirectUrl.startsWith("//")
                || redirectUrl.contains("\\")) {

            return "/";
        }

        return redirectUrl;
    }

    // =====================================================
    // SEND NOTIFICATION - ANDROID + WEBSITE
    // =====================================================

    public String send(
            String token,
            String notificationId,
            String type,
            String title,
            String body,
            String redirectUrl
    ) throws FirebaseMessagingException {

        long startTime = System.currentTimeMillis();

        log.info(
                "FirebasePushService.send: IN | notificationId={} type={}",
                notificationId,
                type
        );

        try {

            if (token == null || token.isBlank()) {
                throw new IllegalArgumentException(
                        "FCM token is missing"
                );
            }

            String safeType = type == null ? "" : type;

            String safeTitle =
                    title == null ? "GetNearShop" : title;

            String safeBody =
                    body == null ? "" : body;

            String safeId =
                    notificationId == null ? "" : notificationId;

            String channelId = getChannelId(safeType);

            String route = getSafeRoute(redirectUrl);

            String sound = getSound(channelId);

            boolean urgent =
                    "ORDER_PLACED".equals(safeType)
                    || "NEW_ORDER".equals(safeType)
                    || "ORDER_REMINDER".equals(safeType);

            log.info(
                    "Preparing Firebase message | id={} channel={} sound={}",
                    safeId,
                    channelId,
                    sound
            );

            // =============================================
            // ANDROID NOTIFICATION
            // =============================================

            AndroidNotification androidNotification =
        AndroidNotification.builder()

                .setTitle(safeTitle)

                .setBody(safeBody)

                .setChannelId(channelId)

                .setSound(sound)

                .setTag(safeId.isBlank() ? null : safeId)

                .setColor("#16A34A")

                .setPriority(
                        AndroidNotification.Priority.HIGH
                )

                .setDefaultVibrateTimings(true)

                .setVisibility(
                        AndroidNotification.Visibility.PRIVATE
                )

                .build();
            // =============================================
            // ANDROID CONFIGURATION
            // =============================================

            AndroidConfig androidConfig =
                    AndroidConfig.builder()

                            .setPriority(
                                    AndroidConfig.Priority.HIGH
                            )

                            .setTtl(
                                    urgent
                                            ? 600_000L
                                            : 86_400_000L
                            )

                            .setNotification(
                                    androidNotification
                            )

                            .build();

            // =============================================
            // WEBSITE CONFIGURATION
            // =============================================

            WebpushConfig webpushConfig =
                    WebpushConfig.builder()

                            .putHeader(
                                    "TTL",
                                    urgent ? "600" : "86400"
                            )

                            .setNotification(
                                    WebpushNotification.builder()

                                            .setTitle(safeTitle)

                                            .setBody(safeBody)

                                            .setTag(safeId)

                                            .build()
                            )

                            .setFcmOptions(
                                    WebpushFcmOptions.withLink(
                                            websiteUrl.replaceAll(
                                                    "/+$", ""
                                            ) + route
                                    )
                            )

                            .build();

            // =============================================
            // BUILD FIREBASE MESSAGE
            // =============================================

            Message message = Message.builder()

                    .setToken(token)

                    .setNotification(
                            Notification.builder()

                                    .setTitle(safeTitle)

                                    .setBody(safeBody)

                                    .build()
                    )

                    .setAndroidConfig(androidConfig)

                    .setWebpushConfig(webpushConfig)

                    .putData("notificationId", safeId)

                    .putData("type", safeType)

                    .putData("title", safeTitle)

                    .putData("body", safeBody)

                    .putData("message", safeBody)

                    .putData("channelId", channelId)

                    .putData("redirectUrl", route)

                    .build();

            // =============================================
            // SEND FIREBASE MESSAGE
            // =============================================

            String firebaseMessageId =
                    messaging.send(message);

            log.info(
                    "FirebasePushService.send: SUCCESS | "
                            + "notificationId={} "
                            + "channelId={} "
                            + "firebaseMessageId={}",
                    safeId,
                    channelId,
                    firebaseMessageId
            );

            return firebaseMessageId;

        } catch (FirebaseMessagingException e) {

            log.error(
                    "FirebasePushService.send: FAILED | "
                            + "notificationId={} "
                            + "errorCode={} "
                            + "message={}",
                    notificationId,
                    e.getMessagingErrorCode(),
                    e.getMessage(),
                    e
            );

            throw e;

        } catch (RuntimeException e) {

            log.error(
                    "FirebasePushService.send: FAILED | notificationId={}",
                    notificationId,
                    e
            );

            throw e;

        } finally {

            log.info(
                    "FirebasePushService.send: OUT | "
                            + "notificationId={} executionTime={}ms",
                    notificationId,
                    System.currentTimeMillis() - startTime
            );
        }
    }

    // =====================================================
    // BACKWARD COMPATIBLE ANDROID METHOD
    // =====================================================

    public String sendAndroidNotification(
            String token,
            Long notificationId,
            String type,
            String title,
            String message,
            String redirectUrl
    ) throws FirebaseMessagingException {

        return send(
                token,
                notificationId == null
                        ? ""
                        : notificationId.toString(),
                type,
                title,
                message,
                redirectUrl
        );
    }
}