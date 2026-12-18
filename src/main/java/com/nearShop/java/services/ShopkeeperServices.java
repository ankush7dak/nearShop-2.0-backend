package com.nearShop.java.services;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.nearShop.java.auth.controller.AuthController;
import com.nearShop.java.dto.AddProductDTO;
import com.nearShop.java.dto.ShopDTO;
import com.nearShop.java.dto.ProductDTO;

import com.nearShop.java.dto.ShopSubCategoryDTO;
import com.nearShop.java.dto.RequestDTO.NavDTO;
import com.nearShop.java.dto.ResponseDTO.CustomerDTO;
import com.nearShop.java.dto.ResponseDTO.MyOrderResponseDTO;
import com.nearShop.java.dto.ResponseDTO.OrderItemResponseDTO;
import com.nearShop.java.dto.ResponseDTO.ShopInventoryDataDTO;
import com.nearShop.java.dto.ResponseDTO.ShopProfileDTO;
import com.nearShop.java.dto.ResponseDTO.ShopkeeperDashboardDTO;
import com.nearShop.java.dto.ResponseDTO.UserDTO;
import com.nearShop.java.entity.Category;
import com.nearShop.java.entity.CustomerShop;
import com.nearShop.java.entity.Order;
import com.nearShop.java.entity.OrderItem;
import com.nearShop.java.entity.Product;
import com.nearShop.java.entity.Shop;
import com.nearShop.java.entity.ShopSubcategory;
import com.nearShop.java.entity.SubCategory;
import com.nearShop.java.entity.User;
import com.nearShop.java.enums.NotificationType;
import com.nearShop.java.repository.CategoryRepository;
import com.nearShop.java.repository.CustomerShopRepository;
import com.nearShop.java.repository.OrderRepository;
import com.nearShop.java.repository.ProductRepository;
import com.nearShop.java.repository.ShopRepository;
import com.nearShop.java.repository.ShopSubcategoryRepository;
import com.nearShop.java.repository.SubCategoryRepository;
import com.nearShop.java.repository.UserRepository;
import com.nearShop.java.utilities.NearShopUtility;
import java.util.Optional;
import java.util.List;

import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ShopkeeperServices {
    @Autowired
    NearShopUtility objNearShopUtility;
    @Autowired
    UserRepository objUserRepository;
    @Autowired
    CategoryRepository objCategoryRepository;
    @Autowired
    R2Service objR2Service;
    @Autowired
    ShopRepository objShopRepository;
    @Autowired
    SubCategoryRepository objSubCategoryRepository;
    @Autowired
    ShopSubcategoryRepository objShopSubcategoryRepository;
    @Autowired
    ProductRepository objProductRepository;
    @Autowired
    ModelMapper objModelMapper;
    @Autowired
    OrderRepository objOrderRepository;
    @Autowired
    CustomerShopRepository objCustomerShopRepository;
    @Autowired
    NotificationService objNotificationService;

    public boolean isShopRegistered(Long userId) {
        // TODO Auto-generated method stub
        // String status = objUserRepository.findByUser_id(userId);
        int isShopEntryAvailable = objShopRepository.findShopByOwnerId(userId);

        if (isShopEntryAvailable == 0)
            return false;
        return true;

    }

    public List<String> getAllShopCategories() {
        // TODO Auto-generated method stub
        return objCategoryRepository.findAllCategories();
    }

    public boolean registerShop(ShopDTO shopDTO, MultipartFile logo, Long userId) throws IOException {

        // Convert userId to Long
        try {
            Long id = userId;

            // Fetch user properly (not Optional)
            User user = objUserRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));

            // Fetch category by name
            Category category = objCategoryRepository.findByName(shopDTO.getCategoryName())
                    .orElseThrow(() -> new RuntimeException("Category not found"));

            // Create Shop object
            Shop shop = new Shop();
            shop.setOwner(user);
            shop.setShopName(shopDTO.getShopName());
            shop.setAddress(shopDTO.getAddress());
            shop.setDescription(shopDTO.getDescription());
            shop.setClosingTime((shopDTO.getClosingTime()));
            shop.setOpeningTime((shopDTO.getOpeningTime()));
            shop.setCategory(category);
            shop.setStatus("PENDING");
            shop.setLatitude(Double.parseDouble(shopDTO.getLatitude()));
            shop.setLongitude(Double.parseDouble(shopDTO.getLongitude()));
            shop.setIsActive(false);
            shop.setMobile(shopDTO.getMobile());
            // Handle logo (optional)
            if (logo != null && !logo.isEmpty()) {
                shop.setLogoUrl(objR2Service.uploadFile(logo));
            }

            // Save to database
            objShopRepository.save(shop);
            // ShopApplication objSA = new ShopApplication();
            // objSA.setShopName(shopDTO.getShopName());
            // objSA.setCategory(category.getName());
            // objSA.setDescription(shopDTO.getDescription());
            // objSA.setOwnerUserId(userId);
            // objSA.setAddress(shopDTO.getAddress());
            // objSA.setAppliedAt(LocalDateTime.now());
            // objSA.setCity(shopDTO.getCity());
            // objSA.setPincode(shopDTO.getPincode());
            // objSA.setOwnerEmail(user.getEmail());
            // objSA.setOwnerPhone(user.getMobile());

        } catch (Exception e) {
            return false;
        }

        return true; // now returning true after saving
    }

    public List<String> getShopSubCategories(Long userId) {
        // TODO Auto-generated method stub
        Long categoryId = objShopRepository.getShopCategoryId(userId);
        Long shopId = objShopRepository.getShopId(userId);
        List<String> shopSubCategories = objShopSubcategoryRepository.findBy_Id(shopId);
        shopSubCategories.addAll(objSubCategoryRepository.getShopSubCategories(categoryId));
        return shopSubCategories;

    }

    public void addShopSubCategory(ShopSubCategoryDTO shopSubCategoryDTO, Long shopId) {
        // TODO Auto-generated method stub
        final Logger logger = LoggerFactory.getLogger(AuthController.class);

        logger.info("Request received to add subcategory for shopId: {}", shopId);

        try {

            ShopSubcategory objShopSubcategory = new ShopSubcategory();
            objShopSubcategory.setName(shopSubCategoryDTO.getName());
            objShopSubcategory.setIsActive(shopSubCategoryDTO.isActive());

            Optional<Shop> shop = objShopRepository.findById(shopId);

            if (shop.isEmpty()) {
                logger.error("Shop not found for shopId: {}", shopId);
                throw new RuntimeException("Shop not found with id: " + shopId);
            }
            objShopSubcategory.setCategory(shop.get().getCategory());
            objShopSubcategory.setShop(shop.get());

            objShopSubcategoryRepository.save(objShopSubcategory);

            logger.info("Subcategory '{}' saved successfully for shopId: {}",
                    shopSubCategoryDTO.getName(), shopId);

        } catch (Exception e) {

            logger.error("Error while adding subcategory for shopId: {}", shopId, e);
            throw new RuntimeException("Failed to add subcategory", e);
        }
    }

    public String addProduct(AddProductDTO addProductDTO, Long userId, String productImageLink) {
        // TODO Auto-generated method stub
        Product product = new Product();
        Long shopId = objShopRepository.getShopId(userId);
        if (objProductRepository.getProductCountForShop(shopId, addProductDTO.getName()) != 0) {
            return "This product is Already Present!!";
        }

        Optional<Shop> shop = objShopRepository.findById(shopId);
        product.setName(addProductDTO.getName());
        product.setPrice(addProductDTO.getPrice());
        product.setIsAvailable(addProductDTO.getIsAvailable());
        product.setShop(shop.get());
        product.setStock(addProductDTO.getStock());
        product.setWeight(addProductDTO.getWeight());
        product.setCost(addProductDTO.getCost());
        product.setDescription(addProductDTO.getDescription());
        product.setImageLink(productImageLink);

        Integer isSubCategory = objSubCategoryRepository.getSubCategoryCount(addProductDTO.getShopSubcategoryName());
        if (isSubCategory >= 1) {
            Optional<SubCategory> subCategory = objSubCategoryRepository
                    .findByName(addProductDTO.getShopSubcategoryName());
            if (subCategory.isPresent()) {
                product.setSubcategory(subCategory.get());
            }
        } else {
            Optional<ShopSubcategory> shopSubCategory = objShopSubcategoryRepository
                    .findByName(addProductDTO.getShopSubcategoryName());
            if (shopSubCategory.isPresent()) {
                product.setShopSubcategory(shopSubCategory.get());
            }

        }
        objProductRepository.save(product);
        return "Product Added Successfully!!";

    }

    public ShopkeeperDashboardDTO getDashboardData(Long userId) {
        // TODO Auto-generated method stub
        Long shopId = objShopRepository.getShopId(userId);
        ShopkeeperDashboardDTO objShopkeeperDashboardDTO = new ShopkeeperDashboardDTO();
        String productCount = objProductRepository.getProductCount(shopId);
        String totalRevenue = objOrderRepository.getTotalRevenue(shopId);
        if (totalRevenue == null)
            totalRevenue = "0";
        String newOrders = objOrderRepository.getNewOrdersCount(shopId);
        objShopkeeperDashboardDTO.setShopRegistered(
                objShopRepository.findShopByOwnerId(userId) != 0);

        objShopkeeperDashboardDTO.setProductCount(Integer.valueOf(productCount));
        objShopkeeperDashboardDTO.setTotalRevenue(Double.valueOf(totalRevenue));
        objShopkeeperDashboardDTO.setNewOrders(Integer.valueOf(newOrders));
        return objShopkeeperDashboardDTO;
    }

    public ShopInventoryDataDTO getAllInvertoryData(ShopInventoryDataDTO objShopInventoryDataDTO, Long userId) {
        try {
            Long shopId = objShopRepository.getShopId(userId);
            List<Product> productList = objProductRepository.findByShop_Id(shopId);
            List<ProductDTO> productDTOList = productList.stream().map(product -> {
                ProductDTO dto = objModelMapper.map(product, ProductDTO.class);
                dto.setShopId(product.getShop().getId());
                if (product.getShopSubcategory() != null) {
                    dto.setShopSubcategoryName(product.getShopSubcategory().getName());
                } else if (product.getSubcategory() != null) {
                    dto.setSubcategoryName(product.getSubcategory().getName());
                }
                return dto;
            }).toList();
            objShopInventoryDataDTO.setProductDTOList(productDTOList);
            return objShopInventoryDataDTO;
        } catch (Exception e) {
            objShopInventoryDataDTO.setErrCode("ERROR");
            objShopInventoryDataDTO.setErrMsg(e.getMessage());
            return objShopInventoryDataDTO;
        }
    }

    public String updateProduct(ProductDTO productDTO, Long userId, MultipartFile productimage) {
        // TODO Auto-generated method stub
        Optional<Product> objProduct = objProductRepository.findById(productDTO.getProductId());
        String link = null;
        if (null != objProduct && objProduct.isPresent()) {
            Product product = objProduct.get();
            product.setCost(productDTO.getCost());
            product.setDescription(productDTO.getDescription());
            product.setIsAvailable(productDTO.getIsAvailable());
            product.setPrice(productDTO.getPrice());
            product.setStock(productDTO.getStock());
            if (productimage != null) {
                link = objR2Service.uploadFile(productimage);
                product.setImageLink(link);
            }
            objProductRepository.save(product);
            return link;
        } else {
            throw new RuntimeException("Product not found");
        }
    }

    public ShopProfileDTO getShopProfile(
            ShopProfileDTO objShopProfileDTO,
            Long userId) {

        UserDTO userDTO = new UserDTO();
        ShopDTO shopDTO = new ShopDTO();

        // Validate user ID
        if (userId == null) {
            throw new IllegalArgumentException("User ID must not be null");
        }

        // Fetch user details
        Optional<User> user = objUserRepository.findById(userId);

        if (user.isPresent()) {
            userDTO = objModelMapper.map(user.get(), UserDTO.class);
            userDTO.setId(user.get().getId());
        }

        objShopProfileDTO.setUserDTO(userDTO);

        // Fetch shop ID
        Long shopId = objShopRepository.getShopId(userId);

        // Shop not registered
        if (shopId == null) {
            objShopProfileDTO.setShopDTO(null);
            objShopProfileDTO.setLogoUrl(null);

            return objShopProfileDTO;
        }

        // Fetch shop details
        Optional<Shop> shop = objShopRepository.findById(shopId);

        // Shop entity does not exist
        if (shop.isEmpty()) {
            objShopProfileDTO.setShopDTO(null);
            objShopProfileDTO.setLogoUrl(null);

            return objShopProfileDTO;
        }

        Shop shop_ = shop.get();

        shopDTO = objModelMapper.map(shop_, ShopDTO.class);

        shopDTO.setId(shop_.getId());
        shopDTO.setStatus(shop_.getStatus());
        shopDTO.setExpectedReopenAt(shop_.getExpectedReopenAt());

        if (shop_.getCategory() != null) {
            shopDTO.setCategoryName(
                    shop_.getCategory().getName());
        }

        objShopProfileDTO.setLogoUrl(shop_.getLogoUrl());
        objShopProfileDTO.setShopDTO(shopDTO);

        return objShopProfileDTO;
    }

    public String updateShopProfile(HttpServletRequest req, ShopProfileDTO objShopProfileDTO) {
        // TODO Auto-generated method stub
        try {
            Long userId = objNearShopUtility.getUserIdUsingRequest(req);
            Long shopId = objShopRepository.getShopId(userId);

            Optional<User> objUser = objUserRepository.findById(userId);
            Optional<Shop> objShop = objShopRepository.findById(shopId);

            if (objUser.isPresent()) {
                User user = objUser.get();
                user.setEmail(objShopProfileDTO.getUserDTO().getEmail());
                user.setName(objShopProfileDTO.getUserDTO().getName());
                objUserRepository.save((user));
            }

            if (objShop.isPresent()) {
                Shop shop = objShop.get();
                if (objShopProfileDTO.getLogo() != null) {
                    shop.setLogoUrl(objR2Service.uploadFile(objShopProfileDTO.getLogo()));
                }
                shop.setAddress(objShopProfileDTO.getShopDTO().getAddress());
                Optional<Category> category = objCategoryRepository
                        .findByName(objShopProfileDTO.getShopDTO().getCategoryName());
                if (category.isPresent()) {
                    shop.setCategory(category.get());
                }
                shop.setClosingTime(objShopProfileDTO.getShopDTO().getClosingTime());
                shop.setOpeningTime(objShopProfileDTO.getShopDTO().getOpeningTime());
                shop.setDeliveryRange(objShopProfileDTO.getShopDTO().getDeliveryRange());
                shop.setDescription(objShopProfileDTO.getShopDTO().getDescription());
                shop.setShopName(objShopProfileDTO.getShopDTO().getShopName());
                shop.setProvidesDelivery(objShopProfileDTO.getShopDTO().getProvidesDelivery());
                shop.setIsActive(objShopProfileDTO.getShopDTO().getIsActive());
                shop.setMobile(objShopProfileDTO.getShopDTO().getMobile());
                shop.setLatitude(Double.valueOf(objShopProfileDTO.getShopDTO().getLatitude()));
                shop.setLongitude(Double.valueOf(objShopProfileDTO.getShopDTO().getLongitude()));
                objShopRepository.save(shop);
            }
            return "Updated Successfully!!";
        } catch (Exception e) {
            return "Cannot update";
        }
    }

    public NavDTO getNavData(HttpServletRequest req) {
        // TODO Auto-generated method stub
        Long userId = objNearShopUtility.getUserIdUsingRequest(req);
        Long shopId = objShopRepository.getShopId(userId);
        Optional<Shop> shop = objShopRepository.findById(shopId);
        NavDTO objNavDTO = new NavDTO();
        if (shop.isPresent()) {
            objNavDTO.setIsActive(shop.get().getIsActive());
            objNavDTO.setShopName(shop.get().getShopName());
            objNavDTO.setExpectedReopenAt(shop.get().getExpectedReopenAt());
        }
        return objNavDTO;
    }

    public Page<Product> getInventory(Integer page, Integer size, String search, String category,String enDsFilter, Long userId) {
        // TODO Auto-generated method stub
        Long shopId = objShopRepository.getShopId(userId);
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
        if(enDsFilter.equals("")) 
                    return objProductRepository.searchProductsAll(search, cat_id, shopId, pageable);
 
        return objProductRepository.searchProducts(search, cat_id, shopId,enDsFilter.equals("1") ? true:false, pageable);
    }

    // @Transactional(readOnly = true)
    public Page<MyOrderResponseDTO> getMyOrders(
            Long userId,
            Integer page,
            Integer size,
            String status,
            String search) {

        if (userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User is not authenticated");
        }

        Long shopId = objShopRepository.getShopId(userId);

        if (shopId == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Shop not found");
        }

        // Validate pagination
        page = page == null ? 0 : Math.max(page, 0);

        size = size == null
                ? 10
                : Math.min(Math.max(size, 1), 50);

        // Normalize status
        status = status == null || status.isBlank()
                ? "ALL"
                : status.trim().toUpperCase(Locale.ROOT);

        // Normalize search
        search = search == null
                ? ""
                : search.trim();

        // Validate order status
        Set<String> allowedStatuses = Set.of(
                "ALL",
                "PLACED",
                "CONFIRMED",
                "PROCESSING",
                "READY_FOR_PICKUP",
                "DELIVERED",
                "CANCELLED");

        if (!allowedStatuses.contains(status)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid order status");
        }

        Pageable pageable = PageRequest.of(page, size);

        Page<Order> orders = objOrderRepository.findShopOrdersByFilters(
                shopId,
                status,
                search,
                pageable);

        return orders.map(this::convertToDTO);
    }

    // Accept an order
    @Transactional
    public Order acceptOrder(Long userId, Long orderId) {

        Order order = getOwnedOrder(userId, orderId);

        if (!"PLACED".equals(order.getOrderStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only newly placed orders can be accepted");
        }

        order.setOrderStatus("CONFIRMED");
        Order updatedOrder = objOrderRepository.save(order);
        objNearShopUtility.notifyOrderStatus(updatedOrder);
        return updatedOrder;
    }

    // Reject a newly placed order
    @Transactional
    public Order rejectOrder(Long userId, Long orderId) {

        Order order = getOwnedOrder(userId, orderId);

        if (!"PLACED".equals(order.getOrderStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only newly placed orders can be rejected");
        }

        order.setOrderStatus("CANCELLED");
        Order updatedOrder = objOrderRepository.save(order);
        objNearShopUtility.notifyOrderStatus(updatedOrder);
        return updatedOrder;
    }

    // Update preparation or delivery status
    @Transactional
    public Order updateOrderStatus(
            Long userId,
            Long orderId,
            String newStatus) {

        Order order = getOwnedOrder(userId, orderId);

        String currentStatus = order.getOrderStatus();

        boolean validTransition = switch (currentStatus) {
            case "CONFIRMED" ->
                "PROCESSING".equals(newStatus);

            case "PROCESSING" ->
                "READY_FOR_PICKUP".equals(newStatus)
                        || "DELIVERED".equals(newStatus);

            case "READY_FOR_PICKUP" ->
                "DELIVERED".equals(newStatus);

            default -> false;
        };

        if (!validTransition) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid status transition from "
                            + currentStatus + " to " + newStatus);
        }

        order.setOrderStatus(newStatus);

        Order updatedOrder = objOrderRepository.save(order);
        objNearShopUtility.notifyOrderStatus(updatedOrder);
        return updatedOrder;
    }

    // Security check: the order must belong to one of this user's shops
    private Order getOwnedOrder(Long userId, Long orderId) {

        List<Shop> shops = objShopRepository.findByOwner_Id(userId);

        Set<Long> shopIds = shops.stream()
                .map(Shop::getId)
                .collect(Collectors.toSet());

        if (shopIds.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not own any shops");
        }

        Order order = objOrderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"));

        if (!shopIds.contains(order.getShopId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to access this order");
        }

        return order;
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
        objUserRepository.findById(order.getUserId())
                .ifPresent(user -> {
                    dto.setProfileImageUrl(user.getProfileImage());
                    dto.setMobileNo(user.getMobile());
                    dto.setCustomerName(user.getName());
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
        objProductRepository.findById(item.getProductId())
                .ifPresent(product -> {
                    dto.setProductImageUrl(product.getImageLink());
                    dto.setDescription(product.getDescription());

                });
        BigDecimal total = item.getPrice().multiply(
                BigDecimal.valueOf(item.getQuantity()));
        dto.setItemTotal(

                total);

        return dto;
    }

   public Page<CustomerDTO> getCustomers(
        Long userId,
        String search,
        Pageable pageable
) {

    Long shopId = objShopRepository.getShopId(userId);

    return objCustomerShopRepository.findCustomersByShopId(
            shopId,
            search,
            pageable
    );
}

    public CustomerDTO searchCustomer(Long customerId) {

        Optional<User> customer = objUserRepository.findById(customerId);

        if (customer.isEmpty()) {
            throw new RuntimeException(
                    "Customer not found with ID: " + customerId);
        }

        User user = customer.get();

        return new CustomerDTO(
                user.getId(),
                user.getName(),
                user.getMobile(),
                user.getEmail(),
                null,
                user.getProfileImage());
    }

    public String addNewCustomer(Long shopId, Long customerId) {
        // TODO Auto-generated method stub

        User customer = objUserRepository.findById(customerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer not found"));

        if (shopId == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Shop not found for this shopkeeper");
        }

        boolean exists = objCustomerShopRepository
                .existsByCustomer_IdAndShop_Id(
                        customerId,
                        shopId);

        if (exists) {
            return "Customer is already mapped to your shop";
        }

        Shop shop = objShopRepository.findById(shopId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Shop not found"));

        CustomerShop mapping = new CustomerShop();
        mapping.setCustomer(customer);
        mapping.setShop(shop);
        mapping.setCreatedAt(LocalDateTime.now());

        objCustomerShopRepository.save(mapping);
        objNotificationService.createNotification(
                shop.getOwner().getId(),
                shopId,
                NotificationType.NEW_CUSTOMER,
                "New Customer Joined!",
                "A new customer has connected with your shop.",
                customerId,
                "/shopkeeper/mycustomers",
                "NEW_CUSTOMER:" + mapping.getId()

        );
        return "Customer added to your shop successfully";
    }

    @Transactional
    public boolean updateShopStatus(
            Long shopId,
            boolean isActive,
            LocalDateTime localDate) {

        if (shopId == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Shop not found");
        }

        Shop shop = objShopRepository.findById(shopId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Shop not found"));

        // Only approved shops can update their status
        if (!"APPROVED".equalsIgnoreCase(shop.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your shop is not approved");
        }

        // Validate expected reopening time
        if (!isActive && localDate != null) {

            LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Kolkata"));

            if (!localDate.isAfter(now)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Reopening time must be in the future");
            }
        }

        shop.setIsActive(isActive);

        // Clear reopening time when shop opens
        shop.setExpectedReopenAt(
                isActive ? null : localDate);

        objShopRepository.save(shop);

        return isActive;
    }

    public String getcustomerTotalCount(Long userId) {
        // TODO Auto-generated method stub
        Long shopId = objShopRepository.getShopId(userId);
        String customerTotalCount = objCustomerShopRepository.getCustomerTotalCount(shopId);
        return customerTotalCount;
          }

}