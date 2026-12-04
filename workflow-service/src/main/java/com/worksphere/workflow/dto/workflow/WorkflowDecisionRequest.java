package com.worksphere.workflow.dto.workflow;

import com.worksphere.workflow.domain.enums.RequestStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WorkflowDecisionRequest(
    @NotNull(message = "Decision is required")
    RequestStatus decision,

    @Size(max = 1000, message = "Comment must be at most 1000 characters")
    String comment
) {
}
