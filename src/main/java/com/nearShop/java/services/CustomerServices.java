package com.nearShop.java.services;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.nearShop.java.controllers.ImageController;
import com.nearShop.java.dto.OrderItemDTO;
import com.nearShop.java.dto.ProductDTO;
import com.nearShop.java.dto.RequestDTO.OrderRequestDTO;
import com.nearShop.java.dto.RequestDTO.UpdateCustomerProfileRequest;
import com.nearShop.java.dto.ResponseDTO.CustomerProfileDTO;
import com.nearShop.java.dto.ResponseDTO.MyOrderResponseDTO;
import com.nearShop.java.dto.ResponseDTO.OrderItemResponseDTO;
import com.nearShop.java.dto.ResponseDTO.customersMyOrders.PaginationResponseDTO;
import com.nearShop.java.entity.Cart;
import com.nearShop.java.entity.CartItem;
import com.nearShop.java.entity.Category;
import com.nearShop.java.entity.Order;
import com.nearShop.java.entity.OrderItem;
import com.nearShop.java.entity.Product;
import com.nearShop.java.entity.Shop;
import com.nearShop.java.entity.ShopSubcategory;
import com.nearShop.java.entity.SubCategory;
import com.nearShop.java.entity.User;
import com.nearShop.java.repository.CartItemRepository;
import com.nearShop.java.repository.CartRepository;
import com.nearShop.java.repository.CategoryRepository;
import com.nearShop.java.repository.OrderRepository;
import com.nearShop.java.repository.ProductRepository;
import com.nearShop.java.repository.ShopRepository;
import com.nearShop.java.repository.ShopSubcategoryRepository;
import com.nearShop.java.repository.SubCategoryRepository;
import com.nearShop.java.repository.UserRepository;

import jakarta.persistence.EntityNotFoundException;

@Service
public class CustomerServices {

    private final PasswordEncoder passwordEncoder = null;

    @Autowired
    ShopRepository objShopRepository;
    @Autowired
    SubCategoryRepository objSubCategoryRepository;
    @Autowired
    ProductRepository objProductRepository;
    @Autowired
    ShopSubcategoryRepository objShopSubcategoryRepository;
    @Autowired
    CategoryRepository objcCategoryRepository;
    @Autowired
    CartRepository objCartRepository;
    @Autowired
    CartItemRepository objCartItemRepository;
    @Autowired
    OrderRepository objOrderRepository;
    @Autowired
    UserRepository objUserRepository;
    @Autowired
    R2Service objR2Service;

    public Page<Product> getProductsForShopId(Integer page, Integer size, String search, String category, Long shopId) {
        // TODO Auto-generated method stub

        Pageable pageable = PageRequest.of(page, size, Sort.by("price").ascending());
        Optional<ShopSubcategory> shopSubCat = objShopSubcategoryRepository.findByName(category);
        Long cat_id = null;
        if (shopSubCat.isPresent()) {
            cat_id = shopSubCat.get().getShopSubCategoryId();
        } else {
            Optional<SubCategory> subcat = objSubCategoryRepository.findByName(category);
            if (subcat.isPresent()) {
                cat_id = subcat.get().getSubCategoryId();
            }
        }

        return objProductRepository.searchProductsForCustomer(search, cat_id, shopId, pageable);
    }

    public List<String> getSelectedShopSubCategories(Long shopId) {
        // TODO Auto-generated method stub
        Long categoryId = objShopRepository.getShopCategoryIdByShopId(shopId);
        List<String> shopSubCategories = objShopSubcategoryRepository.findBy_Id(shopId);
        shopSubCategories.addAll(objSubCategoryRepository.getShopSubCategories(categoryId));
        return shopSubCategories;

    }

    public Page<Shop> getShopData(String shopSearch, String shopCategory, Long shopDistanceRange, Integer shopPage,
            Integer shopSize, Double userLatitude, Double userLongitude, Long customerId ,Boolean searchLinkedShop) {
        // TODO Auto-generated method stub
        Pageable pageable = PageRequest.of(shopPage, shopSize);
        Optional<Category> cat = objcCategoryRepository.findByName(shopCategory);
        Long catId = null;
        if (cat.isPresent()) {
            catId = cat.get().getId();
        }

        if(searchLinkedShop){
            return objShopRepository.fetchShopData(shopSearch, catId, shopDistanceRange, userLatitude, userLongitude,
                pageable, customerId);
        }

        return objShopRepository.fetchShopDataUnlinked(shopSearch, catId, shopDistanceRange, userLatitude, userLongitude,
                pageable, customerId);
    }

    public Map<Long, Integer> getCartQuantities(Long userId) {
        Optional<Cart> cart = objCartRepository.getCartData(userId);

        if (!cart.isPresent()) {
            return new HashMap<>();
        }

        List<CartItem> items = objCartItemRepository.getAllCartData(cart.get().getCartId());

        Map<Long, Integer> result = new HashMap<>();

        for (CartItem item : items) {
            result.put(item.getProductId(), item.getQuantity());
        }

        return result;
    }

    @Transactional
    public void placeOrder(Long userId, OrderRequestDTO orderRequest, Cart cart) {
        // TODO Auto-generated method stub

        try {
            Order order = new Order();

            order.setUserId(userId);
            order.setShopId(orderRequest.getShopId());

            order.setSubtotal(orderRequest.getSubtotal());
            order.setDiscount(orderRequest.getDiscount());
            order.setDiscountAmount(orderRequest.getDiscountAmount());
            order.setDeliveryFee(orderRequest.getDeliveryFee());
            order.setTotalAmount(orderRequest.getTotalAmount());
            order.setCouponCode(orderRequest.getCouponCode());
            order.setTotalItems(orderRequest.getTotalItems());

            order.setOrderDate(
                    orderRequest.getOrderDate() != null
                            ? orderRequest.getOrderDate()
                            : OffsetDateTime.now());

            order.setOrderStatus("PLACED");

            // Create Order Items
            ArrayList<OrderItem> orderItems = new ArrayList<>();

            for (OrderItemDTO itemDTO : orderRequest.getItems()) {

                OrderItem orderItem = new OrderItem();

                orderItem.setProductId(itemDTO.getProductId());
                orderItem.setProductName(itemDTO.getProductName());
                orderItem.setPrice(itemDTO.getPrice());
                orderItem.setQuantity(itemDTO.getQuantity());
                orderItem.setItemTotal(itemDTO.getItemTotal());

                // Important: set parent order
                orderItem.setOrder(order);

                orderItems.add(orderItem);
            }

            order.setItems(orderItems);

            // Save order + order items
            objOrderRepository.save(order);

            // Clear cart after successful order
            cart.getItems().clear();
            objCartRepository.save(cart);
        } catch (Exception e) {
            throw new RuntimeException("Error occurred while placing the order: " + e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public PaginationResponseDTO<MyOrderResponseDTO> getMyOrders(
            Long userId,
            int page,
            int size,
            String status,
            String search,
            String sort) {

        if (page < 0 || size < 1 || size > 50) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid pagination parameters");
        }

        if (!Set.of(
                "All",
                "Active",
                "Delivered",
                "Cancelled").contains(status)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid order status");
        }

        if (!Set.of("newest", "oldest").contains(sort)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid sorting parameter");
        }

        Sort.Direction direction = "oldest".equals(sort)
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(direction, "orderDate", "id"));

        Slice<MyOrderResponseDTO> orders = objOrderRepository.findCustomerOrders(
                userId,
                status,
                search == null ? "" : search.trim(),
                pageable).map(this::convertToDTO);

        return new PaginationResponseDTO<>(
                orders.getContent(),
                orders.getNumber(),
                orders.getSize(),
                orders.isLast());
    }

    private MyOrderResponseDTO convertToDTO(Order order) {

        MyOrderResponseDTO dto = new MyOrderResponseDTO();

        dto.setOrderId(order.getOrderId());
        dto.setUserId(order.getUserId());
        dto.setShopId(order.getShopId());

        // Fetch shop name
        objShopRepository.findById(order.getShopId())
                .ifPresent(shop -> {
                    dto.setShopName(shop.getShopName());
                    dto.setShopProfileImage(shop.getLogoUrl());
                });

        dto.setSubtotal(order.getSubtotal());
        dto.setDiscount(order.getDiscount());
        dto.setDiscountAmount(order.getDiscountAmount());
        dto.setDeliveryFee(order.getDeliveryFee());
        dto.setTotalAmount(order.getTotalAmount());

        dto.setCouponCode(order.getCouponCode());
        dto.setTotalItems(order.getTotalItems());
        dto.setOrderDate(order.getOrderDate());

        dto.setOrderStatus(
                order.getOrderStatus() == null
                        ? null
                        : order.getOrderStatus().toString());

        List<OrderItemResponseDTO> itemDTOs = order.getItems().stream()
                .map(this::convertItemToDTO)
                .toList();

        dto.setItems(itemDTOs);

        return dto;
    }

    private OrderItemResponseDTO convertItemToDTO(OrderItem item) {

        OrderItemResponseDTO dto = new OrderItemResponseDTO();

        dto.setOrderItemId(item.getOrderItemId());
        dto.setProductId(item.getProductId());
        dto.setProductName(item.getProductName());
        dto.setQuantity(item.getQuantity());
        dto.setPrice(item.getPrice());
        BigDecimal total = item.getPrice().multiply(
                BigDecimal.valueOf(item.getQuantity()));
        dto.setItemTotal(

                total);

        return dto;
    }

    private User getCustomer(Long customerId) {
        User user = objUserRepository.findById(customerId)
                .orElseThrow(() -> new EntityNotFoundException("Customer not found"));

        // Adapt this check if your application uses a different
        // role/status representation.
        return user;
    }

    private CustomerProfileDTO toDTO(User user) {
        return new CustomerProfileDTO(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getMobile(),
                user.getGender(),
                user.getDateOfBirth(),
                user.getAddress(),
                user.getCity(),
                user.getState(),
                user.getPincode(),
                user.getProfileImage());
    }

    @Transactional(readOnly = true)
    public CustomerProfileDTO getProfile(Long customerId) {
        return toDTO(getCustomer(customerId));
    }

    @Transactional
    public CustomerProfileDTO updateProfile(
            Long customerId,
            UpdateCustomerProfileRequest request) {

        User user = getCustomer(customerId);

        if (request.dob() != null &&
                request.dob().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Date of birth cannot be in the future");
        }

        user.setName(request.name().trim());
        user.setGender(request.gender());
        user.setDateOfBirth(request.dob());
        user.setAddress(request.address());
        user.setCity(request.city());
        user.setState(request.state());
        user.setPincode(request.pincode());
        if (request.profileImage() != null) {
            MultipartFile userImage = request.profileImage();
            String userImageUrl = objR2Service.uploadFile(userImage);
            user.setProfileImage(userImageUrl);
        }

        // JPA persists the managed entity at transaction commit.
        return toDTO(objUserRepository.save(user));
    }

    @Transactional
    public void changePassword(
            Long customerId,
            String oldPassword,
            String newPassword) {

        User user = getCustomer(customerId);

        if (!passwordEncoder.matches(
                oldPassword, user.getPassword())) {
            throw new IllegalArgumentException(
                    "Old password is incorrect");
        }

        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException(
                    "New password must contain at least 8 characters");
        }

        if (passwordEncoder.matches(
                newPassword, user.getPassword())) {
            throw new IllegalArgumentException(
                    "New password must differ from the old password");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        objUserRepository.save(user);
    }
}
