
package com.nearShop.java.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Optional email
    @Column(unique = true, nullable = false, length = 100)
    private String email;

    private String name;

    // Login field
    @Column(unique = false, nullable = true, length = 15)
    private String mobile;

    @Column(nullable = true)
    private String password;

    @Column(name = "is_mobile_verified", nullable = false)
    private Boolean isMobileVerified;

    @Column(nullable = false, length = 20)
    private String status;

    // Customer profile fields
    @Column(length = 10)
    private String gender;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(length = 255)
    private String address;

    @Column(length = 100)
    private String city;

    @Column(length = 100)
    private String state;

    @Column(length = 10)
    private String pincode;

    @Column(name = "google_id", unique = true)
    private String googleId;

    @Column(name = "auth_provider", length = 20)
    private String authProvider = "LOCAL";

    @Column(name = "profile_image", length = 500)
    private String profileImage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();

        if (this.status == null) {
            this.status = "ACTIVE";
        }

        if (this.isMobileVerified == null) {
            this.isMobileVerified = false;
        }
    }
}
