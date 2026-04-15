package com.transcriber.users;

import com.transcriber.common.exceptions.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserService {

    @org.springframework.beans.factory.annotation.Autowired
    private UserRepository userRepository;

    public UserDtos.UserResponse getProfile(UUID userId) {
        return userRepository.findById(userId)
                .map(this::toResponse)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    @Transactional
    public UserDtos.UserResponse updateProfile(UUID userId, UserDtos.UpdateProfileRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        if (req.fullName() != null) {
            user.setFullName(req.fullName());
        }
        return toResponse(userRepository.save(user));
    }

    public Page<UserDtos.UserResponse> listUsers(Pageable pageable) {
        return userRepository.findAll(pageable).map(this::toResponse);
    }

    @Transactional
    public UserDtos.UserResponse updateUserRole(UUID userId, UserDtos.AdminUpdateUserRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        user.setRole(User.Role.valueOf(req.role().toUpperCase()));
        return toResponse(userRepository.save(user));
    }

    public UserDtos.UserResponse toResponse(User user) {
        return new UserDtos.UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole().name(),
                user.getCreatedAt()
        );
    }
}
