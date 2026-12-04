package com.worksphere.workflow.repository;

import com.worksphere.workflow.domain.entity.User;
import com.worksphere.workflow.domain.enums.Role;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findByIdAndOrganizationId(UUID id, UUID organizationId);

    List<User> findAllByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);

    List<User> findAllByOrganizationIdAndRole(UUID organizationId, Role role);
}
