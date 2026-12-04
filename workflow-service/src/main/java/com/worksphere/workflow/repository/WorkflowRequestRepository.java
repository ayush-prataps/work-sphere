package com.worksphere.workflow.repository;

import com.worksphere.workflow.domain.entity.WorkflowRequest;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowRequestRepository extends JpaRepository<WorkflowRequest, UUID> {

    Optional<WorkflowRequest> findByIdAndOrganizationId(UUID id, UUID organizationId);

    List<WorkflowRequest> findAllByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);

    List<WorkflowRequest> findAllByOrganizationIdAndRequesterIdOrderByCreatedAtDesc(
        UUID organizationId,
        UUID requesterId
    );

    List<WorkflowRequest> findAllByOrganizationIdAndAssignedManagerIdOrderByCreatedAtDesc(
        UUID organizationId,
        UUID assignedManagerId
    );
}
