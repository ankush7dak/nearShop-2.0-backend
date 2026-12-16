package com.nearShop.java.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.nearShop.java.dto.ResponseDTO.CustomerDTO;
import com.nearShop.java.entity.CustomerShop;

@Repository
public interface CustomerShopRepository
        extends JpaRepository<CustomerShop, Long> {

    @Query("""
                SELECT new com.nearShop.java.dto.ResponseDTO.CustomerDTO(
                    u.id,
                    u.name,
                    u.mobile,
                    u.email,
                    cs.createdAt,
                    u.profileImage
                )
                FROM CustomerShop cs
                JOIN cs.customer u
                WHERE cs.shop.id = :shopId
                ORDER BY cs.createdAt DESC
            """)
    List<CustomerDTO> findCustomersByShopId(
            @Param("shopId") Long shopId);

    boolean existsByCustomer_IdAndShop_Id(
            Long customerId,
            Long shopId);

    @Query(value = """
            SELECT new com.nearShop.java.dto.ResponseDTO.CustomerDTO(
                u.id,
                u.name,
                u.mobile,
                u.email,
                cs.createdAt,
                u.profileImage
            )
            FROM CustomerShop cs
            JOIN cs.customer u
            WHERE cs.shop.id = :shopId
            AND (
                :search IS NULL
                OR :search = ''
                OR LOWER(u.name) LIKE LOWER(CONCAT('%', :search, '%'))
                OR u.mobile LIKE CONCAT('%', :search, '%')
                OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))
                OR CAST(u.id AS string) LIKE CONCAT('%', :search, '%')
            )
            ORDER BY cs.createdAt DESC, u.id DESC
            """, countQuery = """
            SELECT COUNT(cs)
            FROM CustomerShop cs
            JOIN cs.customer u
            WHERE cs.shop.id = :shopId
            AND (
                :search IS NULL
                OR :search = ''
                OR LOWER(u.name) LIKE LOWER(CONCAT('%', :search, '%'))
                OR u.mobile LIKE CONCAT('%', :search, '%')
                OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))
                OR CAST(u.id AS string) LIKE CONCAT('%', :search, '%')
            )
            """)
    Page<CustomerDTO> findCustomersByShopId(Long shopId, String search, Pageable pageable);
    @Query(value = """
        SELECT CAST(COUNT(*) AS CHAR)
        FROM customer_shop cs
        WHERE cs.shop_id = :shopId
        """, nativeQuery = true)
    String getCustomerTotalCount(@Param("shopId") Long shopId);
}
