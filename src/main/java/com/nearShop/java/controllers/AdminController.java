
package com.nearShop.java.controllers;

import com.nearShop.java.dto.admin.ShopApplicationResponseDTO;
import com.nearShop.java.services.AdminService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
// @CrossOrigin(origins = {
//     "http://localhost:5173",
//     "https://getnearshop.in",
//     "https://getnearshop.onrender.com"
// }, allowCredentials = "true")
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/shop-applications")
    @PreAuthorize("hasAuthority('admin')")
    public List<ShopApplicationResponseDTO> getAllApplications(
        @RequestParam("activeFilter") String activeFilter) {

        return adminService.getAllApplications(activeFilter);
    }

     @PostMapping("/shop-applications/{id}/{action}")
    public String updateStatus(
        HttpServletRequest req,
        @PathVariable("id") Long id,
        @PathVariable("action") String action,
        @RequestParam("remark") String remark) {


        return adminService.updateStatus(id,action,remark,req);
    }
}
