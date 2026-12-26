package com.ticketbooking.ticketbooking.service;

import com.ticketbooking.ticketbooking.dto.LoginResponse;
import com.ticketbooking.ticketbooking.entity.User;
import com.ticketbooking.ticketbooking.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProfileService {

    private final UserRepository userRepository;

    public ProfileService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public LoginResponse get(Long userId) {
        return toResponse(find(userId));
    }

    @Transactional
    public LoginResponse updateName(Long userId, String name) {
        User user = find(userId);
        user.setName(name.trim());
        return toResponse(userRepository.save(user));
    }

    private User find(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private LoginResponse toResponse(User u) {
        return new LoginResponse(u.getId(), u.getName(), u.getEmail(), u.getRole());
    }
}