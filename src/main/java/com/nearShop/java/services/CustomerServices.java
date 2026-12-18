// package com.nearShop.java.services;

// import java.math.BigDecimal;
// import java.time.LocalDate;
// import java.time.OffsetDateTime;
// import java.util.ArrayList;
// import java.util.HashMap;
// import java.util.List;
// import java.util.Map;
// import java.util.Optional;
// import java.util.Set;

// import org.springframework.beans.factory.annotation.Autowired;
// import org.springframework.data.domain.Page;
// import org.springframework.data.domain.PageRequest;
// import org.springframework.data.domain.Pageable;
// import org.springframework.data.domain.Slice;
// import org.springframework.data.domain.Sort;
// import org.springframework.http.HttpStatus;
// import org.springframework.http.ResponseEntity;
// import org.springframework.security.crypto.password.PasswordEncoder;
// import org.springframework.stereotype.Service;
// import org.springframework.transaction.annotation.Transactional;
// import org.springframework.web.multipart.MultipartFile;
// import org.springframework.web.server.ResponseStatusException;

// import com.nearShop.java.controllers.ImageController;
// import com.nearShop.java.dto.OrderItemDTO;
// import com.nearShop.java.dto.ProductDTO;
// import com.nearShop.java.dto.RequestDTO.OrderRequestDTO;
// import com.nearShop.java.dto.RequestDTO.UpdateCustomerProfileRequest;
// import com.nearShop.java.dto.ResponseDTO.CustomerProfileDTO;
// import com.nearShop.java.dto.ResponseDTO.MyOrderResponseDTO;
// import com.nearShop.java.dto.ResponseDTO.OrderItemResponseDTO;
// import com.nearShop.java.dto.ResponseDTO.customersMyOrders.PaginationResponseDTO;
// import com.nearShop.java.entity.Cart;
// import com.nearShop.java.entity.CartItem;
// import com.nearShop.java.entity.Category;
// import com.nearShop.java.entity.Order;
// import com.nearShop.java.entity.OrderItem;
// import com.nearShop.java.entity.Product;
// import com.nearShop.java.entity.Shop;
// import com.nearShop.java.entity.ShopSubcategory;
// import com.nearShop.java.entity.SubCategory;
// import com.nearShop.java.entity.User;
// import com.nearShop.java.enums.NotificationType;
// import com.nearShop.java.repository.CartItemRepository;
// import com.nearShop.java.repository.CartRepository;
// import com.nearShop.java.repository.CategoryRepository;
// import com.nearShop.java.repository.OrderRepository;
// import com.nearShop.java.repository.ProductRepository;
// import com.nearShop.java.repository.ShopRepository;
// import com.nearShop.java.repository.ShopSubcategoryRepository;
// import com.nearShop.java.repository.SubCategoryRepository;
// import com.nearShop.java.repository.UserRepository;

// import jakarta.persistence.EntityNotFoundException;

// @Service
// public class CustomerServices {

//     private final PasswordEncoder passwordEncoder = null;

//     @Autowired
//     ShopRepository objShopRepository;
//     @Autowired
//     SubCategoryRepository objSubCategoryRepository;
//     @Autowired
//     ProductRepository objProductRepository;
//     @Autowired
//     ShopSubcategoryRepository objShopSubcategoryRepository;
//     @Autowired
//     CategoryRepository objcCategoryRepository;
//     @Autowired
//     CartRepository objCartRepository;
//     @Autowired
//     CartItemRepository objCartItemRepository;
//     @Autowired
//     OrderRepository objOrderRepository;
//     @Autowired
//     UserRepository objUserRepository;
//     @Autowired
//     R2Service objR2Service;
//     @Autowired
//     NotificationService objNotificationService;

//     public Page<Product> getProductsForShopId(Integer page, Integer size, String search, String category, Long shopId) {
//         // TODO Auto-generated method stub

//         Pageable pageable = PageRequest.of(page, size, Sort.by("price").ascending());
//         Optional<ShopSubcategory> shopSubCat = objShopSubcategoryRepository.findByName(category);
//         Long cat_id = null;
//         if (shopSubCat.isPresent()) {
//             cat_id = shopSubCat.get().getShopSubCategoryId();
//         } else {
//             Optional<SubCategory> subcat = objSubCategoryRepository.findByName(category);
//             if (subcat.isPresent()) {
//                 cat_id = subcat.get().getSubCategoryId();
//             }
//         }

//         return objProductRepository.searchProductsForCustomer(search, cat_id, shopId, pageable);
//     }

//     public List<String> getSelectedShopSubCategories(Long shopId) {
//         // TODO Auto-generated method stub
//         Long categoryId = objShopRepository.getShopCategoryIdByShopId(shopId);
//         List<String> shopSubCategories = objShopSubcategoryRepository.findBy_Id(shopId);
//         shopSubCategories.addAll(objSubCategoryRepository.getShopSubCategories(categoryId));
//         return shopSubCategories;

//     }

//     public Page<Shop> getShopData(String shopSearch, String shopCategory, Long shopDistanceRange, Integer shopPage,
//             Integer shopSize, Double userLatitude, Double userLongitude, Long customerId, Boolean searchLinkedShop) {
//         // TODO Auto-generated method stub
//         Pageable pageable = PageRequest.of(shopPage, shopSize);
//         Optional<Category> cat = objcCategoryRepository.findByName(shopCategory);
//         Long catId = null;
//         if (cat.isPresent()) {
//             catId = cat.get().getId();
//         }

//         if (searchLinkedShop) {
//             return objShopRepository.fetchShopData(shopSearch, catId, shopDistanceRange, userLatitude, userLongitude,
//                     pageable, customerId);
//         }

//         return objShopRepository.fetchShopDataUnlinked(shopSearch, catId, shopDistanceRange, userLatitude,
//                 userLongitude,
//                 pageable, customerId);
//     }

//     public Map<Long, Integer> getCartQuantities(Long userId) {
//         Optional<Cart> cart = objCartRepository.getCartData(userId);

//         if (!cart.isPresent()) {
//             return new HashMap<>();
//         }

//         List<CartItem> items = objCartItemRepository.getAllCartData(cart.get().getCartId());

//         Map<Long, Integer> result = new HashMap<>();

//         for (CartItem item : items) {
//             result.put(item.getProductId(), item.getQuantity());
//         }

//         return result;
//     }

//     @Transactional
//     public void placeOrder(Long userId, OrderRequestDTO orderRequest, Cart cart) {
//         // TODO Auto-generated method stub

//         try {
//             Order order = new Order();

//             order.setUserId(userId);
//             order.setShopId(orderRequest.getShopId());

//             order.setSubtotal(orderRequest.getSubtotal());
//             order.setDiscount(orderRequest.getDiscount());
//             order.setDiscountAmount(orderRequest.getDiscountAmount());
//             order.setDeliveryFee(orderRequest.getDeliveryFee());
//             order.setTotalAmount(orderRequest.getTotalAmount());
//             order.setCouponCode(orderRequest.getCouponCode());
//             order.setTotalItems(orderRequest.getTotalItems());

//             order.setOrderDate(
//                     orderRequest.getOrderDate() != null
//                             ? orderRequest.getOrderDate()
//                             : OffsetDateTime.now());

//             order.setOrderStatus("PLACED");

//             // Create Order Items
//             ArrayList<OrderItem> orderItems = new ArrayList<>();

//             for (OrderItemDTO itemDTO : orderRequest.getItems()) {

//                 OrderItem orderItem = new OrderItem();

//                 orderItem.setProductId(itemDTO.getProductId());
//                 orderItem.setProductName(itemDTO.getProductName());
//                 orderItem.setPrice(itemDTO.getPrice());
//                 orderItem.setQuantity(itemDTO.getQuantity());
//                 orderItem.setItemTotal(itemDTO.getItemTotal());

//                 // Important: set parent order
//                 orderItem.setOrder(order);

//                 orderItems.add(orderItem);
//             }

//             order.setItems(orderItems);

//             // Save order + order items
//             Order savedOrder = objOrderRepository.save(order);

//             // Notification service after order placed by customer

//             Shop shop = objShopRepository
//                     .findById(savedOrder.getShopId())
//                     .orElseThrow();

//             Long shopkeeperId = shop.getOwner().getId();

//             objNotificationService.createNotification(

//                     shopkeeperId,

//                     savedOrder.getShopId(),

//                     NotificationType.NEW_ORDER,

//                     "New Order Received!",

//                     "You have received a new order #"
//                             + savedOrder.getOrderId()
//                             + " of ₹"
//                             + savedOrder.getTotalAmount(),

//                     savedOrder.getOrderId(),

//                     "/shopkeeper/orders",

//                     "NEW_ORDER:" + savedOrder.getOrderId()

//             );

//             // Clear cart after successful order
//             cart.getItems().clear();
//             objCartRepository.save(cart);
//         } catch (Exception e) {
//             throw new RuntimeException("Error occurred while placing the order: " + e.getMessage());
//         }
//     }

//     @Transactional(readOnly = true)
//     public PaginationResponseDTO<MyOrderResponseDTO> getMyOrders(
//             Long userId,
//             int page,
//             int size,
//             String status,
//             String search,
//             String sort) {

//         if (page < 0 || size < 1 || size > 50) {
//             throw new ResponseStatusException(
//                     HttpStatus.BAD_REQUEST,
//                     "Invalid pagination parameters");
//         }

//         if (!Set.of(
//                 "All",
//                 "Active",
//                 "Delivered",
//                 "Cancelled").contains(status)) {
//             throw new ResponseStatusException(
//                     HttpStatus.BAD_REQUEST,
//                     "Invalid order status");
//         }

//         if (!Set.of("newest", "oldest").contains(sort)) {
//             throw new ResponseStatusException(
//                     HttpStatus.BAD_REQUEST,
//                     "Invalid sorting parameter");
//         }

//         Sort.Direction direction = "oldest".equals(sort)
//                 ? Sort.Direction.ASC
//                 : Sort.Direction.DESC;

//         Pageable pageable = PageRequest.of(
//                 page,
//                 size,
//                 Sort.by(direction, "orderDate", "id"));

//         Slice<MyOrderResponseDTO> orders = objOrderRepository.findCustomerOrders(
//                 userId,
//                 status,
//                 search == null ? "" : search.trim(),
//                 pageable).map(this::convertToDTO);

//         return new PaginationResponseDTO<>(
//                 orders.getContent(),
//                 orders.getNumber(),
//                 orders.getSize(),
//                 orders.isLast());
//     }

//     private MyOrderResponseDTO convertToDTO(Order order) {

//         MyOrderResponseDTO dto = new MyOrderResponseDTO();

//         dto.setOrderId(order.getOrderId());
//         dto.setUserId(order.getUserId());
//         dto.setShopId(order.getShopId());

//         // Fetch shop name
//         objShopRepository.findById(order.getShopId())
//                 .ifPresent(shop -> {
//                     dto.setShopName(shop.getShopName());
//                     dto.setShopProfileImage(shop.getLogoUrl());
//                 });

//         dto.setSubtotal(order.getSubtotal());
//         dto.setDiscount(order.getDiscount());
//         dto.setDiscountAmount(order.getDiscountAmount());
//         dto.setDeliveryFee(order.getDeliveryFee());
//         dto.setTotalAmount(order.getTotalAmount());

//         dto.setCouponCode(order.getCouponCode());
//         dto.setTotalItems(order.getTotalItems());
//         dto.setOrderDate(order.getOrderDate());

//         dto.setOrderStatus(
//                 order.getOrderStatus() == null
//                         ? null
//                         : order.getOrderStatus().toString());

//         List<OrderItemResponseDTO> itemDTOs = order.getItems().stream()
//                 .map(this::convertItemToDTO)
//                 .toList();

//         dto.setItems(itemDTOs);

//         return dto;
//     }

//     private OrderItemResponseDTO convertItemToDTO(OrderItem item) {

//         OrderItemResponseDTO dto = new OrderItemResponseDTO();

//         dto.setOrderItemId(item.getOrderItemId());
//         dto.setProductId(item.getProductId());
//         dto.setProductName(item.getProductName());
//         dto.setQuantity(item.getQuantity());
//         dto.setPrice(item.getPrice());
//         BigDecimal total = item.getPrice().multiply(
//                 BigDecimal.valueOf(item.getQuantity()));
//         dto.setItemTotal(

//                 total);

//         return dto;
//     }

//     private User getCustomer(Long customerId) {
//         User user = objUserRepository.findById(customerId)
//                 .orElseThrow(() -> new EntityNotFoundException("Customer not found"));

//         // Adapt this check if your application uses a different
//         // role/status representation.
//         return user;
//     }

//     private CustomerProfileDTO toDTO(User user) {
//         return new CustomerProfileDTO(
//                 user.getId(),
//                 user.getName(),
//                 user.getEmail(),
//                 user.getMobile(),
//                 user.getGender(),
//                 user.getDateOfBirth(),
//                 user.getAddress(),
//                 user.getCity(),
//                 user.getState(),
//                 user.getPincode(),
//                 user.getProfileImage());
//     }

//     @Transactional(readOnly = true)
//     public CustomerProfileDTO getProfile(Long customerId) {
//         return toDTO(getCustomer(customerId));
//     }

//     @Transactional
//     public CustomerProfileDTO updateProfile(
//             Long customerId,
//             UpdateCustomerProfileRequest request) {

//         User user = getCustomer(customerId);

//         if (request.dob() != null &&
//                 request.dob().isAfter(LocalDate.now())) {
//             throw new IllegalArgumentException(
//                     "Date of birth cannot be in the future");
//         }

//         user.setName(request.name().trim());
//         user.setGender(request.gender());
//         user.setDateOfBirth(request.dob());
//         user.setAddress(request.address());
//         user.setCity(request.city());
//         user.setState(request.state());
//         user.setPincode(request.pincode());
//         if (request.profileImage() != null) {
//             MultipartFile userImage = request.profileImage();
//             String userImageUrl = objR2Service.uploadFile(userImage);
//             user.setProfileImage(userImageUrl);
//         }

//         // JPA persists the managed entity at transaction commit.
//         return toDTO(objUserRepository.save(user));
//     }

//     @Transactional
//     public void changePassword(
//             Long customerId,
//             String oldPassword,
//             String newPassword) {

//         User user = getCustomer(customerId);

//         if (!passwordEncoder.matches(
//                 oldPassword, user.getPassword())) {
//             throw new IllegalArgumentException(
//                     "Old password is incorrect");
//         }

//         if (newPassword == null || newPassword.length() < 8) {
//             throw new IllegalArgumentException(
//                     "New password must contain at least 8 characters");
//         }

//         if (passwordEncoder.matches(
//                 newPassword, user.getPassword())) {
//             throw new IllegalArgumentException(
//                     "New password must differ from the old password");
//         }

//         user.setPassword(passwordEncoder.encode(newPassword));
//         objUserRepository.save(user);
//     }
// }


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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.nearShop.java.dto.OrderItemDTO;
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
import com.nearShop.java.enums.NotificationType;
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

    private static final Logger log = LoggerFactory.getLogger(CustomerServices.class);

    @Autowired
    private PasswordEncoder passwordEncoder;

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
    @Autowired
    NotificationService objNotificationService;

    public Page<Product> getProductsForShopId(Integer page, Integer size, String search, String category, Long shopId) {
        long started = System.nanoTime();
        log.info("getProductsForShopId: IN | shopId={} page={} size={}", shopId, page, size);
        try {
            Pageable pageable = PageRequest.of(page, size, Sort.by("price").ascending());
            log.debug("getProductsForShopId: resolving shop subcategory | shopId={}", shopId);
            Optional<ShopSubcategory> shopSubCat = objShopSubcategoryRepository.findByName(category);
            Long cat_id = null;
            if (shopSubCat.isPresent()) {
                cat_id = shopSubCat.get().getShopSubCategoryId();
            } else {
                log.debug("getProductsForShopId: looking up global subcategory | shopId={}", shopId);
                Optional<SubCategory> subcat = objSubCategoryRepository.findByName(category);
                if (subcat.isPresent()) {
                    cat_id = subcat.get().getSubCategoryId();
                }
            }

            log.debug("getProductsForShopId: querying products | shopId={} categoryId={}", shopId, cat_id);
            Page<Product> products = objProductRepository.searchProductsForCustomer(search, cat_id, shopId, pageable);
            log.info("getProductsForShopId: products fetched | shopId={} count={} lastPage={}",
                    shopId, products.getNumberOfElements(), products.isLast());
            return products;
        } catch (ResponseStatusException | IllegalArgumentException | EntityNotFoundException e) {
            log.warn("getProductsForShopId: rejected | shopId={} exceptionType={}", shopId, e.getClass().getSimpleName());
            throw e;
        } catch (RuntimeException e) {
            log.error("getProductsForShopId: failed | shopId={}", shopId, e);
            throw e;
        } finally {
            log.info("getProductsForShopId: OUT | shopId={} elapsedMs={}", shopId,
                    (System.nanoTime() - started) / 1_000_000L);
        }
    }

    public List<String> getSelectedShopSubCategories(Long shopId) {
        long started = System.nanoTime();
        log.info("getSelectedShopSubCategories: IN | shopId={}", shopId);
        try {
            log.debug("getSelectedShopSubCategories: fetching shop category | shopId={}", shopId);
            Long categoryId = objShopRepository.getShopCategoryIdByShopId(shopId);
            List<String> shopSubCategories = objShopSubcategoryRepository.findBy_Id(shopId);
            log.debug("getSelectedShopSubCategories: shop-specific categories fetched | shopId={} count={}",
                    shopId, shopSubCategories.size());
            shopSubCategories.addAll(objSubCategoryRepository.getShopSubCategories(categoryId));
            log.info("getSelectedShopSubCategories: categories fetched | shopId={} count={}",
                    shopId, shopSubCategories.size());
            return shopSubCategories;
        } catch (ResponseStatusException | IllegalArgumentException | EntityNotFoundException e) {
            log.warn("getSelectedShopSubCategories: rejected | shopId={} exceptionType={}", shopId, e.getClass().getSimpleName());
            throw e;
        } catch (RuntimeException e) {
            log.error("getSelectedShopSubCategories: failed | shopId={}", shopId, e);
            throw e;
        } finally {
            log.info("getSelectedShopSubCategories: OUT | shopId={} elapsedMs={}", shopId,
                    (System.nanoTime() - started) / 1_000_000L);
        }
    }

    public Page<Shop> getShopData(String shopSearch, String shopCategory, Long shopDistanceRange, Integer shopPage,
            Integer shopSize, Double userLatitude, Double userLongitude, Long customerId, Boolean searchLinkedShop) {
        long started = System.nanoTime();
        log.info("getShopData: IN | customerId={} page={} size={} rangeKm={} linkedOnly={}", customerId, shopPage, shopSize, shopDistanceRange, searchLinkedShop);
        try {
            Pageable pageable = PageRequest.of(shopPage, shopSize);
            log.debug("getShopData: resolving category | customerId={}", customerId);
            Optional<Category> cat = objcCategoryRepository.findByName(shopCategory);
            Long catId = null;
            if (cat.isPresent()) {
                catId = cat.get().getId();
            }

            Page<Shop> shops;
            if (searchLinkedShop) {
                log.debug("getShopData: querying linked shops | customerId={} categoryId={}", customerId, catId);
                shops = objShopRepository.fetchShopData(shopSearch, catId, shopDistanceRange, userLatitude, userLongitude,
                        pageable, customerId);
            } else {
                log.debug("getShopData: querying unlinked shops | customerId={} categoryId={}", customerId, catId);
                shops = objShopRepository.fetchShopDataUnlinked(shopSearch, catId, shopDistanceRange, userLatitude,
                        userLongitude, pageable, customerId);
            }
            log.info("getShopData: shops fetched | customerId={} count={} lastPage={}",
                    customerId, shops.getNumberOfElements(), shops.isLast());
            return shops;
        } catch (ResponseStatusException | IllegalArgumentException | EntityNotFoundException e) {
            log.warn("getShopData: rejected | customerId={} exceptionType={}", customerId, e.getClass().getSimpleName());
            throw e;
        } catch (RuntimeException e) {
            log.error("getShopData: failed | customerId={}", customerId, e);
            throw e;
        } finally {
            log.info("getShopData: OUT | customerId={} elapsedMs={}", customerId,
                    (System.nanoTime() - started) / 1_000_000L);
        }
    }

    public Map<Long, Integer> getCartQuantities(Long userId) {
        long started = System.nanoTime();
        log.info("getCartQuantities: IN | userId={}", userId);
        try {
            log.debug("getCartQuantities: fetching cart | userId={}", userId);
            Optional<Cart> cart = objCartRepository.getCartData(userId);

            if (!cart.isPresent()) {
                log.debug("getCartQuantities: no cart found | userId={}", userId);
                return new HashMap<>();
            }

            log.debug("getCartQuantities: fetching items | cartId={}", cart.get().getCartId());
            List<CartItem> items = objCartItemRepository.getAllCartData(cart.get().getCartId());

            Map<Long, Integer> result = new HashMap<>();

            for (CartItem item : items) {
                log.debug("getCartQuantities: cart item | productId={} quantity={}", item.getProductId(), item.getQuantity());
                result.put(item.getProductId(), item.getQuantity());
            }

            log.info("getCartQuantities: cart quantities fetched | userId={} productCount={}", userId, result.size());
            return result;
        } catch (ResponseStatusException | IllegalArgumentException | EntityNotFoundException e) {
            log.warn("getCartQuantities: rejected | userId={} exceptionType={}", userId, e.getClass().getSimpleName());
            throw e;
        } catch (RuntimeException e) {
            log.error("getCartQuantities: failed | userId={}", userId, e);
            throw e;
        } finally {
            log.info("getCartQuantities: OUT | userId={} elapsedMs={}", userId,
                    (System.nanoTime() - started) / 1_000_000L);
        }
    }

    @Transactional
    public void placeOrder(Long userId, OrderRequestDTO orderRequest, Cart cart) {
        long started = System.nanoTime();
        log.info("placeOrder: IN | userId={}", userId);
        try {
            String stage = "BUILD_ORDER";
            Long orderId = null;
            try {
                log.info("placeOrder: building order | userId={} shopId={}", userId, orderRequest.getShopId());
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
                log.debug("placeOrder: order fields mapped | userId={} shopId={} totalAmount={}",
                        userId, orderRequest.getShopId(), orderRequest.getTotalAmount());
                stage = "BUILD_ORDER_ITEMS";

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
                    log.debug("placeOrder: order item mapped | productId={} quantity={}",
                            itemDTO.getProductId(), itemDTO.getQuantity());
                }

                order.setItems(orderItems);

                // Save order + order items
                stage = "SAVE_ORDER";
                log.info("placeOrder: saving order | userId={} shopId={} itemCount={}",
                        userId, orderRequest.getShopId(), orderItems.size());
                Order savedOrder = objOrderRepository.save(order);
                orderId = savedOrder.getOrderId();
                log.info("placeOrder: order save returned | orderId={} status=PLACED (commit pending)", orderId);

                // Notification service after order placed by customer

                stage = "FETCH_SHOP_OWNER";
                log.debug("placeOrder: fetching shop owner | orderId={} shopId={}", orderId, savedOrder.getShopId());
                Shop shop = objShopRepository
                        .findById(savedOrder.getShopId())
                        .orElseThrow();

                Long shopkeeperId = shop.getOwner().getId();

                stage = "CREATE_NOTIFICATION";
                log.info("placeOrder: invoking NEW_ORDER notification | orderId={} shopId={} recipientId={}",
                        orderId, savedOrder.getShopId(), shopkeeperId);
                objNotificationService.createNotification(

                        shopkeeperId,

                        savedOrder.getShopId(),

                        NotificationType.NEW_ORDER,

                        "New Order Received!",

                        "You have received a new order #"
                                + savedOrder.getOrderId()
                                + " of ₹"
                                + savedOrder.getTotalAmount(),

                        savedOrder.getOrderId(),

                        "/shopkeeper/orders",

                        "NEW_ORDER:" + savedOrder.getOrderId()

                );

                log.info("placeOrder: notification service returned | orderId={}", orderId);

                // Clear cart after successful order
                stage = "CLEAR_CART";
                log.info("placeOrder: clearing cart | orderId={} cartId={}", orderId, cart.getCartId());
                cart.getItems().clear();
                objCartRepository.save(cart);
                log.info("placeOrder: cart save returned | orderId={} cartId={} (commit pending)", orderId, cart.getCartId());
                log.info("placeOrder: service work completed | userId={} orderId={} (commit pending)", userId, orderId);
            } catch (Exception e) {
                log.error("placeOrder: failed | stage={} userId={} orderId={}", stage, userId, orderId, e);
                throw new RuntimeException("Error occurred while placing the order: " + e.getMessage(), e);
            }
        } finally {
            log.info("placeOrder: OUT | userId={} elapsedMs={}", userId,
                    (System.nanoTime() - started) / 1_000_000L);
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
        long started = System.nanoTime();
        log.info("getMyOrders: IN | userId={} page={} size={}", userId, page, size);
        try {
            if (page < 0 || size < 1 || size > 50) {
                log.warn("getMyOrders: invalid pagination | userId={} page={} size={}", userId, page, size);
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid pagination parameters");
            }

            if (!Set.of(
                    "All",
                    "Active",
                    "Delivered",
                    "Cancelled").contains(status)) {
                log.warn("getMyOrders: invalid status filter | userId={}", userId);
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid order status");
            }

            if (!Set.of("newest", "oldest").contains(sort)) {
                log.warn("getMyOrders: invalid sorting filter | userId={}", userId);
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

            log.debug("getMyOrders: querying orders | userId={} status={} sort={}", userId, status, sort);
            Slice<MyOrderResponseDTO> orders = objOrderRepository.findCustomerOrders(
                    userId,
                    status,
                    search == null ? "" : search.trim(),
                    pageable).map(this::convertToDTO);

            log.info("getMyOrders: orders fetched | userId={} count={} lastPage={}",
                    userId, orders.getNumberOfElements(), orders.isLast());
            return new PaginationResponseDTO<>(
                    orders.getContent(),
                    orders.getNumber(),
                    orders.getSize(),
                    orders.isLast());
        } catch (ResponseStatusException | IllegalArgumentException | EntityNotFoundException e) {
            log.warn("getMyOrders: rejected | userId={} exceptionType={}", userId, e.getClass().getSimpleName());
            throw e;
        } catch (RuntimeException e) {
            log.error("getMyOrders: failed | userId={}", userId, e);
            throw e;
        } finally {
            log.info("getMyOrders: OUT | userId={} elapsedMs={}", userId,
                    (System.nanoTime() - started) / 1_000_000L);
        }
    }

    private MyOrderResponseDTO convertToDTO(Order order) {

        log.debug("convertToDTO: IN | orderId={}", order.getOrderId());
        MyOrderResponseDTO dto = new MyOrderResponseDTO();

        dto.setOrderId(order.getOrderId());
        dto.setUserId(order.getUserId());
        dto.setShopId(order.getShopId());

        // Fetch shop name
        log.debug("convertToDTO: fetching shop | orderId={} shopId={}", order.getOrderId(), order.getShopId());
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
        log.debug("convertToDTO: OUT | orderId={} itemCount={}", order.getOrderId(), itemDTOs.size());

        return dto;
    }

    private OrderItemResponseDTO convertItemToDTO(OrderItem item) {

        log.debug("convertItemToDTO: IN | orderItemId={}", item.getOrderItemId());
        OrderItemResponseDTO dto = new OrderItemResponseDTO();

        dto.setOrderItemId(item.getOrderItemId());
        dto.setProductId(item.getProductId());
        dto.setProductName(item.getProductName());
        dto.setQuantity(item.getQuantity());
        dto.setPrice(item.getPrice());
        objProductRepository.findById(item.getProductId())
                .ifPresent(product -> {
                    dto.setProductImageUrl(product.getImageLink());
                    dto.setDescription(product.getDescription());

                });
        BigDecimal total = item.getPrice().multiply(
                BigDecimal.valueOf(item.getQuantity()));
        dto.setItemTotal(total);
        log.debug("convertItemToDTO: OUT | orderItemId={}", item.getOrderItemId());

        return dto;
    }

    private User getCustomer(Long customerId) {
        log.debug("getCustomer: IN | customerId={}", customerId);
        User user = objUserRepository.findById(customerId)
                .orElseThrow(() -> {
                    log.warn("getCustomer: customer not found | customerId={}", customerId);
                    return new EntityNotFoundException("Customer not found");
                });
        log.debug("getCustomer: OUT | customerId={}", customerId);

        // Adapt this check if your application uses a different
        // role/status representation.
        return user;
    }

    private CustomerProfileDTO toDTO(User user) {
        log.debug("toDTO: IN | customerId={}", user.getId());
        CustomerProfileDTO dto = new CustomerProfileDTO(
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
        log.debug("toDTO: OUT | customerId={}", user.getId());
        return dto;
    }

    @Transactional(readOnly = true)
    public CustomerProfileDTO getProfile(Long customerId) {
        long started = System.nanoTime();
        log.info("getProfile: IN | customerId={}", customerId);
        try {
            CustomerProfileDTO profile = toDTO(getCustomer(customerId));
            log.info("getProfile: profile fetched | customerId={}", customerId);
            return profile;
        } catch (ResponseStatusException | IllegalArgumentException | EntityNotFoundException e) {
            log.warn("getProfile: rejected | customerId={} exceptionType={}", customerId, e.getClass().getSimpleName());
            throw e;
        } catch (RuntimeException e) {
            log.error("getProfile: failed | customerId={}", customerId, e);
            throw e;
        } finally {
            log.info("getProfile: OUT | customerId={} elapsedMs={}", customerId,
                    (System.nanoTime() - started) / 1_000_000L);
        }
    }

    @Transactional
    public CustomerProfileDTO updateProfile(
            Long customerId,
            UpdateCustomerProfileRequest request) {
        long started = System.nanoTime();
        log.info("updateProfile: IN | customerId={}", customerId);
        try {
            User user = getCustomer(customerId);

            if (request.dob() != null &&
                    request.dob().isAfter(LocalDate.now())) {
                log.warn("updateProfile: invalid date of birth | customerId={}", customerId);
                throw new IllegalArgumentException(
                        "Date of birth cannot be in the future");
            }

            log.debug("updateProfile: applying profile changes | customerId={}", customerId);
            user.setName(request.name().trim());
            user.setGender(request.gender());
            user.setDateOfBirth(request.dob());
            user.setAddress(request.address());
            user.setCity(request.city());
            user.setState(request.state());
            user.setPincode(request.pincode());
            user.setMobile(request.phone());
            if (request.profileImage() != null) {
                MultipartFile userImage = request.profileImage();
                log.info("updateProfile: uploading profile image | customerId={}", customerId);
                String userImageUrl = objR2Service.uploadFile(userImage);
                log.info("updateProfile: image upload returned | customerId={}", customerId);
                user.setProfileImage(userImageUrl);
            }

            // JPA persists the managed entity at transaction commit.
            log.debug("updateProfile: saving profile | customerId={}", customerId);
            CustomerProfileDTO profile = toDTO(objUserRepository.save(user));
            log.info("updateProfile: profile save returned | customerId={} (commit pending)", customerId);
            return profile;
        } catch (ResponseStatusException | IllegalArgumentException | EntityNotFoundException e) {
            log.warn("updateProfile: rejected | customerId={} exceptionType={}", customerId, e.getClass().getSimpleName());
            throw e;
        } catch (RuntimeException e) {
            log.error("updateProfile: failed | customerId={}", customerId, e);
            throw e;
        } finally {
            log.info("updateProfile: OUT | customerId={} elapsedMs={}", customerId,
                    (System.nanoTime() - started) / 1_000_000L);
        }
    }

    @Transactional
    public void changePassword(
            Long customerId,
            String oldPassword,
            String newPassword) {
        long started = System.nanoTime();
        log.info("changePassword: IN | customerId={}", customerId);
        try {
            User user = getCustomer(customerId);

            log.debug("changePassword: verifying old password | customerId={}", customerId);
            if (!passwordEncoder.matches(
                    oldPassword, user.getPassword())) {
                log.warn("changePassword: old password verification failed | customerId={}", customerId);
                throw new IllegalArgumentException(
                        "Old password is incorrect");
            }

            if (newPassword == null || newPassword.length() < 8) {
                log.warn("changePassword: password length validation failed | customerId={}", customerId);
                throw new IllegalArgumentException(
                        "New password must contain at least 8 characters");
            }

            if (passwordEncoder.matches(
                    newPassword, user.getPassword())) {
                log.warn("changePassword: new password matches old password | customerId={}", customerId);
                throw new IllegalArgumentException(
                        "New password must differ from the old password");
            }

            log.debug("changePassword: encoding and saving new password | customerId={}", customerId);
            user.setPassword(passwordEncoder.encode(newPassword));
            objUserRepository.save(user);
            log.info("changePassword: password save returned | customerId={} (commit pending)", customerId);
        } catch (ResponseStatusException | IllegalArgumentException | EntityNotFoundException e) {
            log.warn("changePassword: rejected | customerId={} exceptionType={}", customerId, e.getClass().getSimpleName());
            throw e;
        } catch (RuntimeException e) {
            log.error("changePassword: failed | customerId={}", customerId, e);
            throw e;
        } finally {
            log.info("changePassword: OUT | customerId={} elapsedMs={}", customerId,
                    (System.nanoTime() - started) / 1_000_000L);
        }
    }
}
