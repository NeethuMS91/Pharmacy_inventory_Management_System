package com.Pharmacy.Carepulse.repository;

import com.Pharmacy.Carepulse.model.Role;
import com.Pharmacy.Carepulse.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    List<User> findByRole(Role role);
    List<User> findByRoleIn(List<Role> roles);
}
