package com.nearShop.java.dto.ResponseDTO;

import org.springframework.data.domain.Page;


import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MyCustomersDTO {
    Page<CustomerDTO> customerDTO;
    String customerTotalCount;
}
