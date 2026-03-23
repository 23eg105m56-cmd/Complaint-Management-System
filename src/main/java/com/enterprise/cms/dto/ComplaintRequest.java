package com.enterprise.cms.dto;

import com.enterprise.cms.entity.Priority;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ComplaintRequest {
    @NotBlank(message = "Title is required")
    @Size(max = 150)
    String title;

    @NotBlank(message = "Description is required")
    String description;

    Priority priority = Priority.MEDIUM;

    /** When true, submitter identity is hidden from staff. */
    boolean anonymous = false;
}
