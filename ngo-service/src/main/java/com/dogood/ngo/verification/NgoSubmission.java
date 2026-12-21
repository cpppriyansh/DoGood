package com.dogood.ngo.verification;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record NgoSubmission(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 80) String registrationNumber,
        @NotBlank @Size(max = 2000) String description,
        @NotBlank @Email @Size(max = 255) String contactEmail,
        @NotBlank @Size(max = 30) String phone,
        @NotBlank @Size(max = 255) String street,
        @NotBlank @Size(max = 100) String city,
        @NotBlank @Size(max = 100) String state,
        @NotBlank @Size(max = 12) String pincode,
        @NotNull @Digits(integer = 2, fraction = 6) @DecimalMin("-90") @DecimalMax("90") BigDecimal latitude,
        @NotNull @Digits(integer = 3, fraction = 6) @DecimalMin("-180") @DecimalMax("180") BigDecimal longitude
) {
}
