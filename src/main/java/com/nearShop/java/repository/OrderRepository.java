package com.nearShop.java.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;

import com.nearShop.java.entity.Order;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByUserIdOrderByOrderDateDesc(Long userId);

    // Customer orders with pagination, searching and filtering
    @Query("""
            SELECT o
            FROM Order o
            LEFT JOIN Shop s ON s.id = o.shopId

            WHERE o.userId = :userId

            AND (
                :status = 'All'

                OR (
                    :status = 'Active'
                    AND o.orderStatus IN (
                        'PLACED',
                        'CONFIRMED',
                        'PROCESSING',
                        'READY_FOR_PICKUP'
                    )
                )

                OR (
                    :status = 'Delivered'
                    AND o.orderStatus = 'DELIVERED'
                )

                OR (
                    :status = 'Cancelled'
                    AND o.orderStatus = 'CANCELLED'
                )
            )

            AND (
                :search = ''

                OR CAST(o.orderId AS string)
                    LIKE CONCAT('%', :search, '%')

                OR CAST(o.shopId AS string)
                    LIKE CONCAT('%', :search, '%')

                OR LOWER(s.shopName)
                    LIKE CONCAT('%', LOWER(:search), '%')

                OR EXISTS (
                    SELECT i
                    FROM OrderItem i
                    WHERE i.order = o
                    AND LOWER(i.productName)
                        LIKE CONCAT('%', LOWER(:search), '%')
                )
            )
            """)
    Slice<Order> findCustomerOrders(
            @Param("userId") Long userId,
            @Param("status") String status,
            @Param("search") String search,
            Pageable pageable);

    // Shopkeeper orders with pagination
    Page<Order> findByShopIdOrderByOrderDateDesc(
            Long shopId,
            Pageable pageable);

    // Find a specific shop order
    Optional<Order> findByOrderIdAndShopId(
            Long orderId,
            Long shopId);

    // Shopkeeper total revenue
    @Query(value = """
            SELECT COALESCE(SUM(ords.total_amount), 0)
            FROM nearshop.orders ords
            WHERE ords.shop_id = ?1
            AND ords.order_status = 'DELIVERED'
            """, nativeQuery = true)
    String getTotalRevenue(Long shopId);

    // Shopkeeper new order count
    @Query(value = """
            SELECT COUNT(*)
            FROM nearshop.orders ords
            WHERE ords.shop_id = ?1
            AND ords.order_status = 'PLACED'
            """, nativeQuery = true)
    String getNewOrdersCount(Long shopId);

    @Query(value = """
            SELECT o.*
            FROM orders o
            WHERE o.shop_id = :shopId

            AND (
                :status = 'ALL'
                OR o.order_status = :status
            )

            AND (
                :search = ''

                OR CAST(o.order_id AS CHAR)
                    LIKE CONCAT('%', :search, '%')

                OR CAST(o.user_id AS CHAR)
                    LIKE CONCAT('%', :search, '%')
            )

            ORDER BY o.order_date DESC, o.order_id DESC
            """,

            countQuery = """
                    SELECT COUNT(*)
                    FROM orders o
                    WHERE o.shop_id = :shopId

                    AND (
                        :status = 'ALL'
                        OR o.order_status = :status
                    )

                    AND (
                        :search = ''

                        OR CAST(o.order_id AS CHAR)
                            LIKE CONCAT('%', :search, '%')

                        OR CAST(o.user_id AS CHAR)
                            LIKE CONCAT('%', :search, '%')
                    )
                    """,

            nativeQuery = true)
    Page<Order> findShopOrdersByFilters(
            @Param("shopId") Long shopId,
            @Param("status") String status,
            @Param("search") String search,
            Pageable pageable);
}