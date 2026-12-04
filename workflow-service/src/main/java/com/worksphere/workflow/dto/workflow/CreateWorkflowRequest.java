package com.worksphere.workflow.dto.workflow;

import com.worksphere.workflow.domain.enums.RequestType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateWorkflowRequest(
    @NotBlank(message = "Title is required")
    @Size(max = 160, message = "Title must be at most 160 characters")
    String title,

    @NotBlank(message = "Description is required")
    @Size(max = 2000, message = "Description must be at most 2000 characters")
    String description,

    @NotNull(message = "Request type is required")
    RequestType requestType,

    @NotNull(message = "Assigned manager ID is required")
    UUID assignedManagerId
) {
}
