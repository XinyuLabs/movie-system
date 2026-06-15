package com.movie.system.service;

import org.springframework.stereotype.Service;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import com.movie.system.common.Result;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.movie.system.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import com.movie.system.dto.request.LoginRequest;
import com.movie.system.dto.response.LoginResponse;
import com.movie.system.dto.request.RegisterRequest;
import com.movie.system.entity.User;
import com.movie.system.repository.UserRepository;

import java.util.Optional;

@Service
@RequiredArgsConstructor // 自动生成构造器（只赋值final字段）
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public Result<LoginResponse> login(LoginRequest req){
        // 检查数据库有没有用户
        Optional<User> userOpt = userRepository.findByUsername(req.getUsername());
        if(userOpt.isEmpty()){
            return Result.badRequest("用户名或密码错误");
            // 故意不说"用户不存在"——防止黑客试探哪些账号已注册
        }
        User user = userOpt.get();

        // 检查密码是否正确
        if(!passwordEncoder.matches(req.getPassword(), user.getPassword())){
            return Result.badRequest("用户名或密码错误");
        }

        // 生成token
        String token = jwtUtil.generateToken(user);

        // 组装响应
        LoginResponse resp = new LoginResponse(token, user);
        return Result.success(resp);
    }

    @Transactional
    public Result<LoginResponse> register(RegisterRequest req){
        User user = new User();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword())); // BCrypt 加密！
        // 如果没有昵称，默认使用用户名
        user.setNickname(req.getNickname() != null ? req.getNickname() : req.getUsername());
        user.setRole("USER"); // 注册默认都是普通用户

        try {
            userRepository.save(user);
        } catch (DataIntegrityViolationException e) {
            return Result.badRequest("用户名已存在");
        }

        // 生成 token 并返回
        String token = jwtUtil.generateToken(user);
        return Result.success(new LoginResponse(token, user));
    }
}
