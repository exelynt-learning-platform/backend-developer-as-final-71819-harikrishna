package com.exelynt.booking.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Request body for POST /resources and PUT /resources/{id}
 */
@Data
public class ResourceRequest {

    @NotBlank(message = "Resource name is required")
    private String name;

    private String description;

    private boolean available = true;
}
