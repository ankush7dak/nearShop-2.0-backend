package com.nearShop.java.dto.ResponseDTO.customersMyOrders;

import java.util.List;

public record PaginationResponseDTO<T>(
        List<T> content,
        int number,
        int size,
        boolean last
) {
}