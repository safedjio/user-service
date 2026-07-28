package com.safedjio.userservice.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class UserDTO {

    private final static int MAX_FIELD_SIZE = 255;

    private Long id;

    @NotBlank
    @Size(max = MAX_FIELD_SIZE)
    private String name;

    @NotBlank
    @Size(max = MAX_FIELD_SIZE)
    private String surname;

    @NotNull
    @Past(message = "Birth date must be in the past")
    private LocalDate birthDate;

    @NotBlank
    @Email
    @Size(max = MAX_FIELD_SIZE)
    private String email;

    @NotNull
    private Boolean active;

    private List<PaymentCardDTO> paymentCards;
}