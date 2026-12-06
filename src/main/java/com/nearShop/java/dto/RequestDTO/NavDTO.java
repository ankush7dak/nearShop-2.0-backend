package com.nearShop.java.dto.RequestDTO;

import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.Data;

@Data
public class NavDTO {
    private String shopName;
    private Boolean isActive;
    private LocalDateTime expectedReopenAt;
}
