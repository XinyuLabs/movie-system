package com.movie.system.security;

import com.movie.system.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.io.Decoders;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.util.Base64;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    public SecretKey getSigningKey() {
        // 构造HMAC密钥
        // 1.把secret字符串转换成UTF-8字节数组
        // 2.使用BASE64对字节数组进行编码
        // 3.使用BASE64对编码后的字节数组进行解码
        // 4.使用解码后的字节数组构造HMAC密钥
        byte[] keyBytes = Decoders.BASE64.decode(
                Base64.getEncoder().encodeToString(secret.getBytes(StandardCharsets.UTF_8)));
        // 为什么编码后又要立马解码？
        // 因为不确定密钥格式，通过编码解码，不管密钥是字符串还是Base64，都可以得到一个字节数组
        return Keys.hmacShaKeyFor(keyBytes); // 根据字节长度自动选择HMAC算法
    }

    public String generateToken(User user) {
        String token = Jwts.builder()
                .subject(user.getId().toString()) // 标准声明主体
                .claim("role", user.getRole()) // 自定义声明，可以放任何东西
                .claim("username", user.getUsername())
                .issuedAt(new Date()) // 标准声明签发时间
                // 标准声明过期时间
                .expiration(new Date(System.currentTimeMillis() + 24 * 60 * 60 * 1000))
                .signWith(getSigningKey()) // 签名
                .compact(); // 生成token
        return token;
    }

    public Long getUserIdFromToken(String token) {
        String subject = Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
        return Long.parseLong(subject);
    }

    public String getUsernameFromToken(String token) {
        Claims claims = Jwts.parser() // 设置解析器
                .verifyWith(getSigningKey()) // 使用密钥验证
                .build() // 使用解析器解析token
                .parseSignedClaims(token) // 拆解token，验证签名，解密payload
                .getPayload();
        // 获取username对象并转换成字符串
        return claims.get("username", String.class);
    }

    public String getRoleFromToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return claims.get("role", String.class);
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }
}
