package com.bank.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public class AccountOpeningRequestDTO {

    @NotBlank(message = "Account type is required")
    @Pattern(regexp = "^(SAVINGS|CURRENT|SALARY)$",
            message = "Account type must be SAVINGS, CURRENT, or SALARY")
    private String accountType;

    @NotNull(message = "Verified opening deposit is required")
    @DecimalMin(value = "0.00", message = "Opening deposit cannot be negative")
    @DecimalMax(value = "99999.99", message = "Opening deposit must be less than ₹1,00,000")
    @Digits(integer = 5, fraction = 2, message = "Opening deposit can have at most two decimal places")
    private BigDecimal openingDeposit;

    @AssertTrue(message = "Confirm that the opening deposit has been received and verified")
    public boolean isFundingVerified() {
        return openingDeposit == null || openingDeposit.signum() == 0 || fundingVerified;
    }

    private boolean fundingVerified;

    public String getAccountType() { return accountType; }
    public void setAccountType(String accountType) { this.accountType = accountType; }
    public BigDecimal getOpeningDeposit() { return openingDeposit; }
    public void setOpeningDeposit(BigDecimal openingDeposit) { this.openingDeposit = openingDeposit; }
    public void setFundingVerified(boolean fundingVerified) { this.fundingVerified = fundingVerified; }
}
