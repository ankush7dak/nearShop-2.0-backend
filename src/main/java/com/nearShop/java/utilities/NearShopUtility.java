package com.nearShop.java.utilities;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import com.nearShop.java.auth.controller.AuthController;
import com.nearShop.java.entity.Order;
import com.nearShop.java.enums.NotificationType;
import com.nearShop.java.repository.RoleRepository;
import com.nearShop.java.security.jwt.JwtUtil;
import com.nearShop.java.services.NotificationService;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class NearShopUtility {
    @Autowired
    RoleRepository objRoleRepository;

    @Autowired
    JwtUtil obJwtUtil;
    @Autowired
    NotificationService objNotificationService;

    Logger logger = LoggerFactory.getLogger(NearShopUtility.class);

    public List<String> getUserRolesByMobile(String mobile) {
        // TODO Auto-generated method stub
        return objRoleRepository.findRoleNamesByMobile(mobile);

    }

    public List<String> getUserRolesByEmail(String email) {
        // TODO Auto-generated method stub
        return objRoleRepository.findRoleNamesByEmail(email);

    }

    public String extractJwtFromCookies(HttpServletRequest request) {

        if (request.getCookies() == null) {
            return null;
        }

        for (Cookie cookie : request.getCookies()) {
            if ("jwt".equals(cookie.getName())) {
                return cookie.getValue();
            }
        }

        return null;
    }

    public Claims claimParser(String token) {
        // TODO Auto-generated method stub
        Claims claims = null;
        try {
            claims = obJwtUtil.extractAllClaims(token);
            Jwts.parserBuilder()
                    .setSigningKey(obJwtUtil.getSignKey())
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (JwtException e) {

        }
        return claims;
    }

    public Long getUserIdUsingRequest(HttpServletRequest request) {
        // TODO Auto-generated method stub
        String token = extractJwtFromCookies(request);
        Claims claims = claimParser(token);
        return claims.get("userId", Long.class);
    }

    public void notifyOrderStatus(Order order) {

        NotificationType type;
        String title;
        String message;

        switch (order.getOrderStatus().toString()) {

            case "CONFIRMED" -> {

                type = NotificationType.ORDER_ACCEPTED;

                title = "Order Accepted";

                message = "Your order has been accepted.";
            }

            case "PROCESSING" -> {

                type = NotificationType.ORDER_PROCESSING;

                title = "Preparing Your Order";

                message = "The shopkeeper is preparing your order.";
            }

            case "READY_FOR_PICKUP" -> {

                type = NotificationType.READY_FOR_PICKUP;

                title = "Ready for pickup";

                message = "Your order is ready for pickup.";
            }

            case "DELIVERED" -> {

                type = NotificationType.ORDER_DELIVERED;

                title = "Order Delivered";

                message = "Your order has been delivered.";
            }

            case "REJECTED", "CANCELLED" -> {

                type = NotificationType.ORDER_REJECTED;

                title = "Order Rejected";

                message = "The shopkeeper could not accept your order.";
            }

            default -> {
                return;
            }
        }

        objNotificationService.createNotification(

                order.getUserId(),

                order.getShopId(),

                type,

                title,

                message + " Order #" + order.getOrderId(),

                order.getOrderId(),

                "/customer/orders",

                type.name() + ":" + order.getOrderId());
    }

}
