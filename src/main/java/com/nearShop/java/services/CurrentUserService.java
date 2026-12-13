package com.nearShop.java.services;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;

@Service
public class CurrentUserService {

    private final JdbcTemplate jdbc;

    public CurrentUserService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Long getUserId(Authentication auth) {

        String subject = auth.getName();

        List<Long> users = jdbc.queryForList("""
            SELECT id
            FROM users
            WHERE mobile = ?
               OR email = ?
            """,
            Long.class,
            subject,
            subject
        );

        if (users.size() != 1) {
            throw new AccessDeniedException(
                "Invalid user"
            );
        }

        return users.get(0);
    }
}