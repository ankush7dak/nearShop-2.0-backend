package com.nearShop.java.services;

import com.google.firebase.messaging.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class FirebasePushService {

    private final FirebaseMessaging messaging;

    @Value("${app.website-url}")
    private String websiteUrl;

    public FirebasePushService(
            FirebaseMessaging messaging
    ) {
        this.messaging = messaging;
    }

    public String getChannelId(String type) {

        return switch (type) {

            case "NEW_ORDER", "ORDER_REMINDER"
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

            case "NEW_CUSTOMER", "ADDED_TO_SHOP"
                -> "customers_v1";

            default -> "general_v1";
        };
    }

    public String send(
            String token,
            String notificationId,
            String type,
            String title,
            String body,
            String redirectUrl
    ) throws FirebaseMessagingException {

        String channelId = getChannelId(type);

        String route = redirectUrl == null
            ? "/"
            : redirectUrl;

        if (!route.startsWith("/")
                || route.startsWith("//")
                || route.contains("\\")) {
            route = "/";
        }

        boolean urgent =
            "NEW_ORDER".equals(type)
            || "ORDER_REMINDER".equals(type);

        Message message = Message.builder()

            .setToken(token)

            .setNotification(
                Notification.builder()
                    .setTitle(title)
                    .setBody(body)
                    .build()
            )

            // Android notification configuration

            .setAndroidConfig(
                AndroidConfig.builder()

                    .setPriority(
                        urgent
                        ? AndroidConfig.Priority.HIGH
                        : AndroidConfig.Priority.NORMAL
                    )

                    .setTtl(
                        urgent
                        ? 600_000L
                        : 86_400_000L
                    )

                    .setNotification(
                        AndroidNotification.builder()
                            .setChannelId(channelId)
                            .setTag(notificationId)
                            .setVisibility(
                                AndroidNotification
                                    .Visibility.PRIVATE
                            )
                            .build()
                    )

                    .build()
            )

            // Website notification configuration

            .setWebpushConfig(
                WebpushConfig.builder()

                    .putHeader(
                        "TTL",
                        urgent ? "600" : "86400"
                    )

                    .setNotification(
                        WebpushNotification.builder()
                            .setTitle(title)
                            .setBody(body)
                            .setTag(notificationId)
                            .build()
                    )

                    .setFcmOptions(
                        WebpushFcmOptions.withLink(
                            websiteUrl + route
                        )
                    )

                    .build()
            )

            // Common data for both platforms

            .putData("notificationId", notificationId)
            .putData("type", type)
            .putData("channelId", channelId)
            .putData("redirectUrl", route)

            .build();

        return messaging.send(message);
    }
}

// package com.nearShop.java.services;

// import com.google.firebase.messaging.*;

// import org.slf4j.Logger;
// import org.slf4j.LoggerFactory;

// import org.springframework.beans.factory.annotation.Value;
// import org.springframework.stereotype.Service;

// @Service
// public class FirebasePushService {

//     private static final Logger log =
//         LoggerFactory.getLogger(FirebasePushService.class);

//     private final FirebaseMessaging messaging;

//     @Value("${app.website-url}")
//     private String websiteUrl;

//     public FirebasePushService(
//             FirebaseMessaging messaging
//     ) {
//         this.messaging = messaging;
//     }

//     public String getChannelId(String type) {

//         return switch (type == null ? "" : type) {

//             case "NEW_ORDER",
//                  "ORDER_PLACED",
//                  "ORDER_REMINDER"
//                 -> "new_orders_v1";

//             case "ORDER_ACCEPTED",
//                  "ORDER_DELIVERED",
//                  "SHOP_APPROVED"
//                 -> "success_v1";

//             case "ORDER_REJECTED",
//                  "ORDER_CANCELLED",
//                  "LOW_STOCK",
//                  "SHOP_REJECTED"
//                 -> "warning_v1";

//             case "NEW_CUSTOMER",
//                  "CUSTOMER_JOINED",
//                  "ADDED_TO_SHOP"
//                 -> "customers_v1";

//             default -> "general_v1";
//         };
//     }

//     public String send(
//             String token,
//             String notificationId,
//             String type,
//             String title,
//             String body,
//             String redirectUrl
//     ) throws FirebaseMessagingException {

//         long start = System.currentTimeMillis();

//         log.info(
//             "FirebasePushService.send: IN | notificationId={} type={}",
//             notificationId,
//             type
//         );

//         try {

//             String safeType = type == null ? "" : type;

//             String channelId = getChannelId(safeType);

//             String route = redirectUrl == null
//                 ? "/"
//                 : redirectUrl;

//             if (!route.startsWith("/")
//                     || route.startsWith("//")
//                     || route.contains("\\")) {

//                 route = "/";
//             }

//             boolean urgent =
//                 "NEW_ORDER".equals(safeType)
//                 || "ORDER_PLACED".equals(safeType)
//                 || "ORDER_REMINDER".equals(safeType);

//             log.info(
//                 "Preparing Firebase message | notificationId={} channelId={} urgent={}",
//                 notificationId,
//                 channelId,
//                 urgent
//             );

//             Message message = Message.builder()

//                 .setToken(token)

//                 .setNotification(
//                     Notification.builder()
//                         .setTitle(title)
//                         .setBody(body)
//                         .build()
//                 )

//                 // ANDROID CONFIGURATION

//                 .setAndroidConfig(
//                     AndroidConfig.builder()

//                         .setPriority(
//                             urgent
//                             ? AndroidConfig.Priority.HIGH
//                             : AndroidConfig.Priority.NORMAL
//                         )

//                         .setTtl(
//                             urgent
//                             ? 600_000L
//                             : 86_400_000L
//                         )

//                         .setNotification(
//                             AndroidNotification.builder()

//                                 .setTitle(title)

//                                 .setBody(body)

//                                 .setChannelId(channelId)

//                                 .setTag(notificationId)

//                                 .setDefaultSound(true)

//                                 .setDefaultVibrateTimings(true)

//                                 // .setNotificationPriority(
//                                 //     AndroidNotification.Priority.HIGH
//                                 // )

//                                 .setVisibility(
//                                     AndroidNotification
//                                         .Visibility.PRIVATE
//                                 )

//                                 .build()
//                         )

//                         .build()
//                 )

//                 // WEBSITE CONFIGURATION

//                 .setWebpushConfig(
//                     WebpushConfig.builder()

//                         .putHeader(
//                             "TTL",
//                             urgent ? "600" : "86400"
//                         )

//                         .setNotification(
//                             WebpushNotification.builder()
//                                 .setTitle(title)
//                                 .setBody(body)
//                                 .setTag(notificationId)
//                                 .build()
//                         )

//                         .setFcmOptions(
//                             WebpushFcmOptions.withLink(
//                                 websiteUrl + route
//                             )
//                         )

//                         .build()
//                 )

//                 // COMMON DATA

//                 .putData(
//                     "notificationId",
//                     notificationId
//                 )

//                 .putData("type", safeType)

//                 .putData("channelId", channelId)

//                 .putData("redirectUrl", route)

//                 .build();

//             String firebaseMessageId =
//                 messaging.send(message);

//             log.info(
//                 "FirebasePushService.send: SUCCESS | notificationId={} channelId={} firebaseMessageId={}",
//                 notificationId,
//                 channelId,
//                 firebaseMessageId
//             );

//             return firebaseMessageId;

//         } catch (FirebaseMessagingException e) {

//             log.error(
//                 "FirebasePushService.send: FAILED | notificationId={} errorCode={} message={}",
//                 notificationId,
//                 e.getMessagingErrorCode(),
//                 e.getMessage(),
//                 e
//             );

//             throw e;

//         } catch (RuntimeException e) {

//             log.error(
//                 "FirebasePushService.send: FAILED | notificationId={}",
//                 notificationId,
//                 e
//             );

//             throw e;

//         } finally {

//             log.info(
//                 "FirebasePushService.send: OUT | notificationId={} executionTime={}ms",
//                 notificationId,
//                 System.currentTimeMillis() - start
//             );
//         }
//     }
// }