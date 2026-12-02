package org.example.guiwu.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.guiwu.entity.User;
import org.example.guiwu.mapper.UserMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 首次启动初始化演示管理员账号。
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public void run(String... args) {
        try {
            initAdmin();
        } catch (Exception e) {
            log.error("初始化演示数据失败，请确认已执行 sql/schema.sql：{}", e.getMessage());
        }
    }

    private void initAdmin() {
        Long count = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, "admin"));
        if (count != null && count > 0) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        User admin = User.builder()
                .username("admin")
                .email("admin@example.com")
                .phone("13800000000")
                .password(passwordEncoder.encode("admin123"))
                .nickname("管理员")
                .gender(0)
                .userType(2)
                .status(1)
                .createdAt(now)
                .updatedAt(now)
                .build();
        userMapper.insert(admin);
        log.info("已创建演示管理员账号：admin / admin123");
    }
}
