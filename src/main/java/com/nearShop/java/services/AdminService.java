
package com.nearShop.java.services;

import com.nearShop.java.dto.admin.ShopApplicationResponseDTO;
import com.nearShop.java.entity.Shop;

import com.nearShop.java.entity.User;
import com.nearShop.java.enums.NotificationType;
import com.nearShop.java.repository.ShopRepository;
import com.nearShop.java.repository.UserRepository;
import com.nearShop.java.utilities.NearShopUtility;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AdminService {
    @Autowired
    private final ShopRepository objShopRepository;
    @Autowired
    private NearShopUtility objnearshShopUtility;
    @Autowired
    private UserRepository objuUserRepository;
    @Autowired
    private NotificationService objNotificationService;


    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd MMM yyyy");

    @Transactional(readOnly = true)
    public List<ShopApplicationResponseDTO> getAllApplications(String activeFilter) {
        List<Shop> applications;
        if(!activeFilter.equals("ALL")){
        applications = objShopRepository.getAllApplicationsPending(activeFilter);}
        else{
            applications = objShopRepository.getAllApplications();
        }

        return applications.stream()
                .map(this::convertToDTO)
                .toList();
    }

    private ShopApplicationResponseDTO convertToDTO(
            Shop application) {

        ShopApplicationResponseDTO dto = new ShopApplicationResponseDTO();

        dto.setShopId(application.getId());

        // dto.setApplicationNo(
        // application.getApplicationNumber()
        // );

        dto.setShopName(application.getShopName());
        User user = application.getOwner();
        dto.setOwnerName(user.getName());

        dto.setEmail(user.getEmail());

        dto.setPhone(user.getMobile());

        dto.setCategory(application.getCategory().getName());

        dto.setAddress(application.getAddress());

        dto.setCity(user.getCity());

        dto.setState(user.getState());

        dto.setPincode(user.getPincode());

        dto.setDescription(application.getDescription());

        dto.setSubmittedDate(
                application.getCreatedAt());

        dto.setStatus(
                application.getStatus());
        dto.setAppRejRemarks(application.getAppRejRemarks());
        dto.setLogoUrl(application.getLogoUrl());

        

        return dto;
    }

    public String updateStatus(Long id, String action, String remark,HttpServletRequest req) {
        // TODO Auto-generated method stub
        Optional<Shop> shop = objShopRepository.findById(id);
        Optional<User> user = objuUserRepository.findById(objnearshShopUtility.getUserIdUsingRequest(req));
        if(shop.get()!= null){
            if(action.equals("APPROVED")){
                shop.get().setStatus(action);
                shop.get().setAppRejRemarks("APPROVED");
                shop.get().setApprovedAt(LocalDateTime.now());
                if(user.get()!=null){
                    shop.get().setApprovedBy(user.get());
                }
                objShopRepository.save(shop.get());
                
                objNotificationService.createNotification(

                        shop.get().getOwner().getId(),

                        shop.get().getId(),

                        NotificationType.SHOP_APPROVED,

                       

                        "Shop Approved"
                               ,
                        "Your Shop " + shop.get().getShopName() + " Approved now!",

                        shop.get().getId(),

                        "/shopkeeper/dashboard",

                        "SHOP_APPROVED:" + shop.get().getId()

                );
                return "APPROVED";
            }
            else{
                shop.get().setStatus(action);
                shop.get().setAppRejRemarks(remark);
                //shop.get().setApprovedAt(LocalDateTime.now());
                //shop.get().setApprovedBy("admin");
                objShopRepository.save(shop.get());
                return "REJECTED";
            }
        }
        return "FAILED";

    }
}
