package com.enterprise.cms.dto;

import com.enterprise.cms.entity.Priority;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class RegisterRequest {
    @NotBlank String name;
    @Email @NotBlank String email;
    @NotBlank @Size(min = 6) String password;
}
