package com.pawcare.identity;

import com.pawcare.common.Enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @Query("select u from User u where (:q is null or lower(u.fullName) like :q or lower(u.email) like :q) order by u.createdAt desc")
    Page<User> search(@Param("q") String q, Pageable pageable);

    @Query("select u.id from User u where u.active = true and u.alertsOptIn = true and "
            + "(lower(u.state) = lower(:state) or lower(u.city) = lower(:city))")
    List<UUID> findAlertRecipients(@Param("state") String state, @Param("city") String city);

    @Query("select u.id from User u join u.roles r where r = :role and u.active = true")
    List<UUID> findIdsByRole(@Param("role") Role role);
}
