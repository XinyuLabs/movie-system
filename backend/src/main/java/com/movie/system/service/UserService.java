package com.movie.system.service;

import com.movie.system.common.PageResult;
import com.movie.system.dto.request.ChangePasswordRequest;
import com.movie.system.dto.request.UpdateProfileRequest;
import com.movie.system.dto.response.UserDTO;
import com.movie.system.entity.User;
import com.movie.system.repository.OrderRepository;
import com.movie.system.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import java.util.Objects;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;

    // ─── 管理端 ───

    /** 用户列表（分页 + 关键词搜索） */
    public PageResult<UserDTO> listUsers(int page, int pageSize, String keyword) {
        PageRequest pageable = PageRequest.of(page - 1, pageSize);
        Page<User> userPage;
        if (keyword != null && !keyword.isBlank()) {
            userPage = userRepository.findByUsernameContainingOrNicknameContaining(keyword, keyword, pageable);
        } else {
            userPage = userRepository.findAllByOrderByCreateTimeDesc(pageable);
        }

        var list = userPage.getContent().stream().map(u -> {
            long orderCount = orderRepository.countByUserIdAndStatus(u.getId(), "COMPLETED");
            return new UserDTO(u.getId(), u.getUsername(), u.getNickname(), u.getRole(), u.getCreateTime(), orderCount);
        }).collect(Collectors.toList());

        return new PageResult<>(list, userPage.getTotalElements(), page, pageSize);
    }

    /** 管理员重置用户密码为 123456 */
    @Transactional
    public void resetPassword(Long userId) {
        Objects.requireNonNull(userId, "userId must not be null");
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        user.setPassword(passwordEncoder.encode("123456"));
        userRepository.save(user);
    }

    // ─── 用户端 ───

    /** 修改昵称 */
    @Transactional
    public void updateProfile(Long userId, UpdateProfileRequest req) {
        Objects.requireNonNull(userId, "userId must not be null");
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        user.setNickname(req.nickname);
        userRepository.save(user);
    }

    /** 修改密码 */
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        Objects.requireNonNull(userId, "userId must not be null");
        if (!req.newPassword.equals(req.confirmPassword)) {
            throw new IllegalArgumentException("两次输入的密码不一致");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        if (!passwordEncoder.matches(req.oldPassword, user.getPassword())) {
            throw new IllegalArgumentException("旧密码错误");
        }
        user.setPassword(passwordEncoder.encode(req.newPassword));
        userRepository.save(user);
    }
}
