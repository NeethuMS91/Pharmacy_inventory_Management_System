package com.Pharmacy.Carepulse.service.impl;

import com.Pharmacy.Carepulse.model.Role;
import com.Pharmacy.Carepulse.model.User;
import com.Pharmacy.Carepulse.repository.UserRepository;
import com.Pharmacy.Carepulse.service.UserService;
import com.Pharmacy.Carepulse.util.HashUtil;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    public UserServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @PostConstruct
    @Override
    public void createInitialAdmin() {
        if (userRepository.count() == 0) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(HashUtil.hash("admin123"));
            admin.setFullName("System Admin");
            admin.setRole(Role.ADMIN);
            admin.setPhone("9999999999");
            admin.setEmail("admin@carepulse.com");
            admin.setActive(true);
            userRepository.save(admin);
        }
    }

    @Override
    public User saveUser(User user) {
        // Hash password if it is not hashed (length is not 64 chars which is SHA-256 length, or it's a new password update)
        if (user.getPassword() != null && user.getPassword().length() != 64) {
            user.setPassword(HashUtil.hash(user.getPassword()));
        }
        return userRepository.save(user);
    }

    @Override
    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    @Override
    public Optional<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    @Override
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    @Override
    public List<User> getUsersByRole(Role role) {
        return userRepository.findByRole(role);
    }

    @Override
    public List<User> getStaffUsers() {
        return userRepository.findByRoleIn(Arrays.asList(Role.PHARMACIST, Role.STOCK_MANAGER));
    }

    @Override
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    @Override
    public User toggleUserStatus(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        user.setActive(!user.isActive());
        return userRepository.save(user);
    }

    @Override
    public User authenticate(String username, String password) {
        Optional<User> userOpt = userRepository.findByUsername(username);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (user.isActive() && HashUtil.verify(password, user.getPassword())) {
                return user;
            }
        }
        return null;
    }

    @Override
    public boolean changePassword(Long userId, String oldPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        if (HashUtil.verify(oldPassword, user.getPassword())) {
            user.setPassword(HashUtil.hash(newPassword));
            userRepository.save(user);
            return true;
        }
        return false;
    }
}
