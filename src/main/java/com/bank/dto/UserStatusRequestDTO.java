package com.bank.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import jakarta.validation.constraints.Size;

public class UserStatusRequestDTO {

    @NotBlank
    @Pattern(regexp = "^(ACTIVE|PENDING|DISABLED)$",
            message = "Status must be ACTIVE, PENDING, or DISABLED")
    private String status;

    @Size(max = 255, message = "Reason must be 255 characters or fewer")
    private String reason;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
