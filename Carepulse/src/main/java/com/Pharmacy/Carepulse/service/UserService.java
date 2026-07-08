package com.Pharmacy.Carepulse.service;

import com.Pharmacy.Carepulse.model.Role;
import com.Pharmacy.Carepulse.model.User;

import java.util.List;
import java.util.Optional;

public interface UserService {
    User saveUser(User user);
    Optional<User> getUserById(Long id);
    Optional<User> getUserByUsername(String username);
    List<User> getAllUsers();
    List<User> getUsersByRole(Role role);
    List<User> getStaffUsers(); // Pharmacist & Stock Managers
    void deleteUser(Long id);
    User toggleUserStatus(Long id);
    User authenticate(String username, String password);
    boolean changePassword(Long userId, String oldPassword, String newPassword);
    void createInitialAdmin();
}
