package com.safedjio.userservice.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDate;

@Data
public class PaymentCardDTO {

    private Long id;

    @NotNull
    private Long userId;

    @NotBlank
    @Pattern(regexp = "^\\d{16}$")
    private String number;

    @NotBlank
    @Size(max = 255)
    private String holder;

    @NotNull
    @Future
    private LocalDate expirationDate;

    @NotNull
    private Boolean active;
}