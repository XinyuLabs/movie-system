package com.movie.system.repository;

import com.movie.system.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

// JPA 需要继承JpaRepository才能使用自动生成SQL语句
public interface UserRepository extends JpaRepository<User, Long> {
    // 按照这个规则写，JPA会自动生成SQL语句
    // Optional<User>是一个包装类，可以避免空指针异常
    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    // All users, newest first
    Page<User> findAllByOrderByCreateTimeDesc(Pageable pageable);

    // Fuzzy search by username or nickname
    Page<User> findByUsernameContainingOrNicknameContaining(String username, String nickname, Pageable pageable);
}
