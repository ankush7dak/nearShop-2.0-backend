package com.nearShop.java.controllers;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.nearShop.java.dto.ProductDTO;
import com.nearShop.java.dto.ShopDTO;
import com.nearShop.java.dto.RequestDTO.OrderRequestDTO;
import com.nearShop.java.dto.RequestDTO.UpdateCustomerProfileRequest;
import com.nearShop.java.dto.ResponseDTO.CartResponseDTO;
import com.nearShop.java.dto.ResponseDTO.CustomerProfileDTO;
import com.nearShop.java.dto.ResponseDTO.MyOrderResponseDTO;
import com.nearShop.java.dto.ResponseDTO.ShopInventoryDataDTO;
import com.nearShop.java.entity.Cart;
import com.nearShop.java.entity.CartItem;
import com.nearShop.java.entity.Category;
import com.nearShop.java.entity.Product;
import com.nearShop.java.entity.Shop;
import com.nearShop.java.entity.User;
import com.nearShop.java.repository.CartItemRepository;
import com.nearShop.java.repository.CartRepository;
import com.nearShop.java.repository.CategoryRepository;
import com.nearShop.java.repository.ProductRepository;
import com.nearShop.java.repository.ShopRepository;
import com.nearShop.java.services.CustomerServices;
import com.nearShop.java.services.ShopkeeperServices;
import com.nearShop.java.utilities.NearShopUtility;

import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;


@RestController
@RequestMapping("api/customer")
public class CustomerController {
    @Autowired
    CustomerServices objCustomerServices;
    @Autowired
    ModelMapper objModelMapper;
    @Autowired
    CategoryRepository objCategoryRepository;
    @Autowired
    NearShopUtility objNearShopUtility;
    @Autowired
    ShopkeeperServices objShopkeeperServices;
    @Autowired
    CartRepository objCartRepository;
    @Autowired
    CartItemRepository objCartItemRepository;
    @Autowired
    ProductRepository objProductRepository;
    @Autowired
    ShopRepository objShopRepository;

    @GetMapping("/getShopData")
    ResponseEntity<?> getShopData(HttpServletRequest req,
            @RequestParam(name = "shopDistanceRange", defaultValue = "5") Long shopDistanceRange,
@RequestParam(name = "shopSearch", defaultValue = "") String shopSearch,
@RequestParam(name = "shopCategory", required = false) String shopCategory,
@RequestParam(name = "shopPage", defaultValue = "0") Integer shopPage,
@RequestParam(name = "shopSize", defaultValue = "10") Integer shopSize,
@RequestParam(name = "userLatitude") Double userLatitude,
@RequestParam(name = "userLongitude") Double userLongitude,
@RequestParam(name = "searchLinkedShop", defaultValue = "false") Boolean searchLinkedShop) {
        try {
            Long customerId = objNearShopUtility.getUserIdUsingRequest(req);
            Page<Shop> shops = objCustomerServices.getShopData(shopSearch, shopCategory, shopDistanceRange, shopPage,
                    shopSize, userLatitude, userLongitude, customerId,searchLinkedShop);
            List<ShopDTO> shopDtoList = shops.getContent().stream().map(shop -> {
                ShopDTO shopDto = objModelMapper.map(shop, ShopDTO.class);
                // Optional<Category> category =
                // objCategoryRepository.findById(shop.getCategory().getId());
                shopDto.setCategoryName(shop.getCategory().getName());
                if (shop.getOwner() != null) {
                    User user = shop.getOwner();
                    shopDto.setEmail(user.getEmail());
                    // shopDto.setMobile(user.getMobile());
                }
                return shopDto;
            }).toList();
            return ResponseEntity.ok(shopDtoList);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error");
        }
    }

    @GetMapping("/getShopProducts")
    ResponseEntity<?> getShopProducts(HttpServletRequest req,
           @RequestParam(value = "shopId") Long shopId,
@RequestParam(value = "page", defaultValue = "0") Integer page,
@RequestParam(value = "size", defaultValue = "10") Integer size,
@RequestParam(value = "search", defaultValue = "") String search,
@RequestParam(value = "category", defaultValue = "") String category) {
        try {
            ShopInventoryDataDTO objShopInventoryDataDTO = new ShopInventoryDataDTO();
            Page<Product> lstProductPage = objCustomerServices.getProductsForShopId(page, size, search, category,
                    shopId);
            objShopInventoryDataDTO.setProductDTOList(lstProductPage.getContent().stream().map(product -> {
                ProductDTO dto = objModelMapper.map(product, ProductDTO.class);
                dto.setShopId(product.getShop().getId());
                if (product.getShopSubcategory() != null) {
                    dto.setShopSubcategoryName(product.getShopSubcategory().getName());
                } else if (product.getSubcategory() != null) {
                    dto.setSubcategoryName(product.getSubcategory().getName());
                }
                return dto;
            }).toList());
            return ResponseEntity.ok(objShopInventoryDataDTO);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error");
        }
    }

    @GetMapping("/getSelectedShopSubCategories")
    public ResponseEntity<?> getSelectedShopSubCategories(HttpServletRequest request,
            @RequestParam(value = "shopId") Long shopId) {
        try {
            // Logger logger = LoggerFactory.getLogger(getClass());

            List<String> shopSubCategories = objCustomerServices.getSelectedShopSubCategories(shopId);

            return ResponseEntity.ok(shopSubCategories);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }

    }

    @GetMapping("/getCartQuantities")
    public ResponseEntity<?> getCartQuantities(HttpServletRequest req,
            @RequestParam(value = "shopId") Long shopId) {
        Long userId = objNearShopUtility.getUserIdUsingRequest(req); // from session/JWT

        Map<Long, Integer> data = objCustomerServices.getCartQuantities(userId);

        return ResponseEntity.ok(data);
    }

    @GetMapping("/getMyCartData")
    public ResponseEntity<?> getMyCartData(HttpServletRequest req) {
        try {
            Long userId = objNearShopUtility.getUserIdUsingRequest(req); // from session/JWT
            Optional<Cart> cart = objCartRepository.getCartData(userId);
            List<ProductDTO> lstProductDTO = null;
            if (cart.isPresent()) {
                List<Product> lstProducts = objProductRepository.getCartProducts(cart.get().getCartId());

                lstProductDTO = lstProducts.stream().map(product -> {
                    ProductDTO productDTO = objModelMapper.map(product, ProductDTO.class);
                    productDTO.setShopId(product.getShop().getId());
                    if (product.getShopSubcategory() != null) {
                        productDTO.setShopSubcategoryName(product.getShopSubcategory().getName());
                    } else if (product.getSubcategory() != null) {
                        productDTO.setSubcategoryName(product.getSubcategory().getName());
                    }

                    return productDTO;
                }).toList();
            }
            CartResponseDTO cartResponseDTO = new CartResponseDTO();
            cartResponseDTO.setLstProductDTO(lstProductDTO);
            Optional<Shop> shop = objShopRepository.findById(cart.get().getShopId());
            cartResponseDTO.setShopName(shop.get().getShopName());
            cartResponseDTO.setShopProfileUrl(shop.get().getLogoUrl());
            return ResponseEntity.ok(cartResponseDTO);

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error");
        }
    }

    // @GetMapping("/healthStatus")
    // public ResponseEntity<?> healthStatus(HttpServletRequest req) {
    //     try {

    //         return ResponseEntity.ok("Good");

    //     } catch (Exception e) {
    //         return ResponseEntity.status(500).body("Error");
    //     }
    // }

    @PostMapping("/deleteCartItems")
    ResponseEntity<?> deleteCartItems(HttpServletRequest req,
            @RequestParam(value = "shopId") Long shopId) {
        try {
            Long userId = objNearShopUtility.getUserIdUsingRequest(req);
            Optional<Cart> cart = objCartRepository.getCartData(userId);
            objCartItemRepository.deleteCartItems(cart.get().getCartId());
            cart.get().setShopId(shopId);
            objCartRepository.save(cart.get());

            return ResponseEntity.ok("Success");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error");
        }
    }

    @PostMapping("/addOrDeleteToCart")
    ResponseEntity<?> addOrDeleteToCart(HttpServletRequest req,
            @RequestParam(value = "shopId") Long shopId,
@RequestParam(value = "productId") Long productId,
@RequestParam(value = "productPrice") Double productPrice,
@RequestParam(value = "cartTask") String cartTask) {
        try {
            Long userId = objNearShopUtility.getUserIdUsingRequest(req);
            Integer isCartPresent = objCartRepository.isCartAvailable(userId);
            if (isCartPresent < 1) {
                Cart cart = new Cart();
                cart.setShopId(shopId);
                cart.setUserId(userId);
                objCartRepository.save(cart);
            }
            Optional<Cart> cart = objCartRepository.getCartData(userId);
            if (cart.isPresent()) {
                if (!cart.get().getShopId().equals(shopId)) {
                    Integer countOfCartData = objCartItemRepository.getCountOfItems(cart.get().getCartId());
                    if (countOfCartData.equals(0)) {
                        cart.get().setShopId(shopId);
                        objCartRepository.save(cart.get());
                    } else {
                        return ResponseEntity.ok("clearCart");
                    }
                }
            }
            Optional<CartItem> cartItem = objCartItemRepository.getCartItem(productId, cart.get().getCartId());
            if (!cartItem.isPresent()) {
                CartItem cartItemNew = new CartItem();
                cartItemNew.setCart(cart.get());
                cartItemNew.setPrice(productPrice);
                cartItemNew.setProductId(productId);
                cartItemNew.setQuantity(0);
                objCartItemRepository.save(cartItemNew);
                cartItem = objCartItemRepository.getCartItem(productId, cart.get().getCartId());
            }
            if (cartTask.equalsIgnoreCase("add")) {
                cartItem.get().setQuantity(cartItem.get().getQuantity() + 1);
                objCartItemRepository.save(cartItem.get());
            } else if (cartTask.equalsIgnoreCase("delete")) {
                if (cartItem.get().getQuantity() == 1 || cartItem.get().getQuantity() == 0) {
                    objCartItemRepository.delete(cartItem.get());
                } else {
                    cartItem.get().setQuantity(cartItem.get().getQuantity() - 1);
                    objCartItemRepository.save(cartItem.get());
                }
            }
            return ResponseEntity.ok("Success");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error");
        }
    }

    @PostMapping("/placeOrder")
    public ResponseEntity<?> placeOrder(HttpServletRequest req,
            @RequestBody OrderRequestDTO orderRequest) {
        try {
            Long userId = objNearShopUtility.getUserIdUsingRequest(req);
            Optional<Cart> cart = objCartRepository.getCartData(userId);
            if (!cart.isPresent()) {
                return ResponseEntity.status(400).body("Cart is empty");
            }
            // Implementation for placing the order
            objCustomerServices.placeOrder(userId, orderRequest, cart.get());
            return ResponseEntity.ok("Order placed successfully");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error occurred while placing the order");
        }
    }

    @GetMapping("/my-orders")
    public ResponseEntity<?> getMyOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "All") String status,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "newest") String sort,
            HttpServletRequest req) {

        Long userId = objNearShopUtility.getUserIdUsingRequest(req);

        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Authentication required");
        }

        return ResponseEntity.ok(
                objCustomerServices.getMyOrders(
                        userId,
                        page,
                        size,
                        status,
                        search,
                        sort));
    }

    @GetMapping("/profile")
    public ResponseEntity<CustomerProfileDTO> getProfile(
            HttpServletRequest req) {

        Long customerId = objNearShopUtility.getUserIdUsingRequest(req);

        return ResponseEntity.ok(
                objCustomerServices.getProfile(customerId));
    }

    @PutMapping("/profile")
    public ResponseEntity<CustomerProfileDTO> updateProfile(
            @Valid @ModelAttribute UpdateCustomerProfileRequest request,
            HttpServletRequest req) {

        Long customerId = objNearShopUtility.getUserIdUsingRequest(req);

        return ResponseEntity.ok(
                objCustomerServices.updateProfile(customerId, request));
    }

    public record ChangePasswordRequest(
            String oldPassword,
            String newPassword) {
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(
            @RequestBody ChangePasswordRequest request,
            HttpServletRequest req) {

        Long customerId = objNearShopUtility.getUserIdUsingRequest(req);

        if (request.oldPassword() == null ||
                request.newPassword() == null) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Both passwords are required"));
        }

        objCustomerServices.changePassword(
                customerId,
                request.oldPassword(),
                request.newPassword());

        return ResponseEntity.ok(
                Map.of("message", "Password updated successfully"));
    }
}
