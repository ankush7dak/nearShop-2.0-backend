
package com.nearShop.java.dto.admin;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ShopApplicationResponseDTO {

    private Long shopId;


    private String shopName;

    private String ownerName;

    private String email;

    private String phone;

    private String category;

    private String address;

    private String city;

    private String state;

    private String pincode;

    private String description;

    private LocalDateTime submittedDate;
    private String logoUrl;
    private String status;
    private String appRejRemarks;



    
}
