package com.worksphere.workflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.worksphere.workflow.domain.entity.User;
import com.worksphere.workflow.domain.entity.WorkflowRequest;
import com.worksphere.workflow.domain.enums.AuditAction;
import com.worksphere.workflow.domain.enums.RequestStatus;
import com.worksphere.workflow.domain.enums.RequestType;
import com.worksphere.workflow.domain.enums.Role;
import com.worksphere.workflow.dto.workflow.CreateWorkflowRequest;
import com.worksphere.workflow.dto.workflow.WorkflowDecisionRequest;
import com.worksphere.workflow.dto.workflow.WorkflowRequestResponse;
import com.worksphere.workflow.exception.BadRequestException;
import com.worksphere.workflow.exception.InvalidWorkflowStateException;
import com.worksphere.workflow.exception.ResourceNotFoundException;
import com.worksphere.workflow.exception.UnauthorizedTenantAccessException;
import com.worksphere.workflow.grpc.NotificationGrpcClient;
import com.worksphere.workflow.repository.UserRepository;
import com.worksphere.workflow.repository.WorkflowRequestRepository;
import com.worksphere.workflow.security.AuthenticatedUser;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WorkflowRequestServiceTest {

    @Mock
    private WorkflowRequestRepository workflowRequestRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private NotificationGrpcClient notificationGrpcClient;

    @InjectMocks
    private WorkflowRequestService workflowRequestService;

    @Test
    void createRequestPersistsPendingRequestAuditsAndSendsGrpcNotification() {
        UUID orgId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();

        AuthenticatedUser employee = new AuthenticatedUser(employeeId, orgId, "emp@acme.com", Role.EMPLOYEE, true);
        User manager = new User(orgId, "Maya Manager", "maya@acme.com", "hash", Role.MANAGER, "Engineering");
        manager.setId(managerId);

        when(userRepository.findByIdAndOrganizationId(managerId, orgId)).thenReturn(Optional.of(manager));
        when(workflowRequestRepository.save(any(WorkflowRequest.class))).thenAnswer(inv -> {
            WorkflowRequest r = inv.getArgument(0);
            r.setId(requestId);
            return r;
        });

        WorkflowRequestResponse response = workflowRequestService.createRequest(
            employee,
            new CreateWorkflowRequest("Annual Leave", "5 days PTO", RequestType.LEAVE, managerId)
        );

        assertThat(response.status()).isEqualTo(RequestStatus.PENDING);
        assertThat(response.organizationId()).isEqualTo(orgId);
        assertThat(response.assignedManagerId()).isEqualTo(managerId);
        verify(auditLogService).record(
            eq(orgId),
            eq(employeeId),
            eq(AuditAction.REQUEST_CREATED),
            eq("WORKFLOW_REQUEST"),
            eq(requestId),
            any()
        );
        verify(notificationGrpcClient).sendNotification(
            eq(orgId),
            eq(managerId),
            eq(requestId),
            eq("REQUEST_SUBMITTED"),
            any(),
            any()
        );
    }

    @Test
    void createRequestRejectsManagerFromAnotherTenant() {
        UUID orgId = UUID.randomUUID();
        UUID otherOrgManagerId = UUID.randomUUID();
        AuthenticatedUser employee = new AuthenticatedUser(
            UUID.randomUUID(), orgId, "emp@acme.com", Role.EMPLOYEE, true
        );

        when(userRepository.findByIdAndOrganizationId(otherOrgManagerId, orgId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workflowRequestService.createRequest(
            employee,
            new CreateWorkflowRequest("Laptop", "MacBook Pro", RequestType.EQUIPMENT, otherOrgManagerId)
        ))
            .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(workflowRequestRepository, auditLogService, notificationGrpcClient);
    }

    @Test
    void createRequestRejectsNonManagerAssignee() {
        UUID orgId = UUID.randomUUID();
        UUID peerEmployeeId = UUID.randomUUID();
        AuthenticatedUser employee = new AuthenticatedUser(
            UUID.randomUUID(), orgId, "emp@acme.com", Role.EMPLOYEE, true
        );
        User peer = new User(orgId, "Peer", "peer@acme.com", "hash", Role.EMPLOYEE, "Engineering");
        peer.setId(peerEmployeeId);

        when(userRepository.findByIdAndOrganizationId(peerEmployeeId, orgId)).thenReturn(Optional.of(peer));

        assertThatThrownBy(() -> workflowRequestService.createRequest(
            employee,
            new CreateWorkflowRequest("Expense", "Travel", RequestType.EXPENSE, peerEmployeeId)
        ))
            .isInstanceOf(BadRequestException.class)
            .hasMessageContaining("MANAGER");
    }

    @Test
    void decideRequestApprovesPendingRequestAndNotifiesRequester() {
        UUID orgId = UUID.randomUUID();
        UUID requesterId = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();

        AuthenticatedUser manager = new AuthenticatedUser(managerId, orgId, "maya@acme.com", Role.MANAGER, true);
        WorkflowRequest existing = new WorkflowRequest(
            orgId, "Travel Expense", "Flight receipt", RequestType.EXPENSE, requesterId, managerId
        );
        existing.setId(requestId);

        when(workflowRequestRepository.findByIdAndOrganizationId(requestId, orgId)).thenReturn(Optional.of(existing));
        when(workflowRequestRepository.save(any(WorkflowRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        WorkflowRequestResponse response = workflowRequestService.decideRequest(
            manager,
            requestId,
            new WorkflowDecisionRequest(RequestStatus.APPROVED, "Looks good")
        );

        assertThat(response.status()).isEqualTo(RequestStatus.APPROVED);
        assertThat(response.decidedById()).isEqualTo(managerId);
        assertThat(response.decisionComment()).isEqualTo("Looks good");
        verify(auditLogService).record(
            eq(orgId),
            eq(managerId),
            eq(AuditAction.REQUEST_APPROVED),
            eq("WORKFLOW_REQUEST"),
            eq(requestId),
            any()
        );
        verify(notificationGrpcClient).sendNotification(
            eq(orgId),
            eq(requesterId),
            eq(requestId),
            eq("REQUEST_APPROVED"),
            any(),
            any()
        );
    }

    @Test
    void decideRequestRejectsUnassignedManagerOrAlreadyFinalizedRequest() {
        UUID orgId = UUID.randomUUID();
        UUID requesterId = UUID.randomUUID();
        UUID assignedManagerId = UUID.randomUUID();
        UUID otherManagerId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();

        WorkflowRequest existing = new WorkflowRequest(
            orgId, "Leave", "PTO", RequestType.LEAVE, requesterId, assignedManagerId
        );
        existing.setId(requestId);
        when(workflowRequestRepository.findByIdAndOrganizationId(requestId, orgId)).thenReturn(Optional.of(existing));

        AuthenticatedUser otherManager = new AuthenticatedUser(
            otherManagerId, orgId, "other@acme.com", Role.MANAGER, true
        );
        assertThatThrownBy(() -> workflowRequestService.decideRequest(
            otherManager, requestId, new WorkflowDecisionRequest(RequestStatus.REJECTED, "No")
        ))
            .isInstanceOf(UnauthorizedTenantAccessException.class);

        existing.setStatus(RequestStatus.APPROVED);
        AuthenticatedUser assignedManager = new AuthenticatedUser(
            assignedManagerId, orgId, "maya@acme.com", Role.MANAGER, true
        );
        assertThatThrownBy(() -> workflowRequestService.decideRequest(
            assignedManager, requestId, new WorkflowDecisionRequest(RequestStatus.REJECTED, "Too late")
        ))
            .isInstanceOf(InvalidWorkflowStateException.class);
    }

    @Test
    void getRequestPreventsEmployeeFromViewingPeerRequest() {
        UUID orgId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        WorkflowRequest existing = new WorkflowRequest(
            orgId, "Leave", "PTO", RequestType.LEAVE, UUID.randomUUID(), UUID.randomUUID()
        );
        existing.setId(requestId);
        when(workflowRequestRepository.findByIdAndOrganizationId(requestId, orgId)).thenReturn(Optional.of(existing));

        AuthenticatedUser anotherEmployee = new AuthenticatedUser(
            UUID.randomUUID(), orgId, "other@acme.com", Role.EMPLOYEE, true
        );
        assertThatThrownBy(() -> workflowRequestService.getRequest(anotherEmployee, requestId))
            .isInstanceOf(UnauthorizedTenantAccessException.class);
    }
}
