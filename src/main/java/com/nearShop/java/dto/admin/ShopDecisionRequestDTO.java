
package com.nearShop.java.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ShopDecisionRequestDTO {

    @NotBlank(message = "Admin remark is required")
    @Size(max = 1000, message = "Remark cannot exceed 1000 characters")
    private String remark;

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
