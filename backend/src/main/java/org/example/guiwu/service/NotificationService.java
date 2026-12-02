package org.example.guiwu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.guiwu.DTO.response.NotificationResponseDTO;
import org.example.guiwu.common.PageQuery;
import org.example.guiwu.common.PageResult;
import org.example.guiwu.entity.Notification;
import org.example.guiwu.exception.BusinessException;
import org.example.guiwu.mapper.NotificationMapper;
import org.example.guiwu.util.JwtTokenUtil;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class NotificationService {

    private static final String UNREAD_KEY_PREFIX = "guiwu:notify:unread:";
    private static final Duration UNREAD_CACHE_TTL = Duration.ofSeconds(60);

    private final NotificationMapper notificationMapper;
    private final RedisCacheService redisCacheService;

    public void create(Long userId, String bizType, String title, String content, Long relatedId) {
        Notification notification = Notification.builder()
                .userId(userId)
                .bizType(bizType)
                .title(title)
                .content(content)
                .relatedId(relatedId)
                .isRead(0)
                .createdAt(LocalDateTime.now())
                .build();
        notificationMapper.insert(notification);
        redisCacheService.delete(unreadKey(userId));
    }

    public PageResult<NotificationResponseDTO> page(PageQuery query) {
        Long userId = JwtTokenUtil.requireCurrentUserId();
        Page<Notification> page = notificationMapper.selectPage(
                new Page<>(query.current(), query.size()),
                new LambdaQueryWrapper<Notification>()
                        .eq(Notification::getUserId, userId)
                        .orderByDesc(Notification::getCreatedAt));

        List<NotificationResponseDTO> records = page.getRecords().stream()
                .map(this::toDto)
                .toList();
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 未读数优先读 Redis 缓存，未命中再查数据库；Redis 不可用时直接查库。
     */
    public long unreadCount() {
        Long userId = JwtTokenUtil.requireCurrentUserId();
        String key = unreadKey(userId);

        String cached = redisCacheService.get(key);
        if (cached != null) {
            try {
                return Long.parseLong(cached);
            } catch (NumberFormatException ignored) {
                // 缓存内容异常时按未命中处理
            }
        }

        long count = notificationMapper.selectCount(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0));
        redisCacheService.set(key, String.valueOf(count), UNREAD_CACHE_TTL);
        return count;
    }

    public void markRead(Long id) {
        Long userId = JwtTokenUtil.requireCurrentUserId();
        Notification notification = notificationMapper.selectById(id);
        if (notification == null || !userId.equals(notification.getUserId())) {
            throw new BusinessException("通知不存在");
        }
        if (Integer.valueOf(1).equals(notification.getIsRead())) {
            return;
        }
        notificationMapper.update(null, new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getId, id)
                .set(Notification::getIsRead, 1));
        redisCacheService.delete(unreadKey(userId));
    }

    public void markAllRead() {
        Long userId = JwtTokenUtil.requireCurrentUserId();
        notificationMapper.update(null, new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0)
                .set(Notification::getIsRead, 1));
        redisCacheService.delete(unreadKey(userId));
    }

    private String unreadKey(Long userId) {
        return UNREAD_KEY_PREFIX + userId;
    }

    private NotificationResponseDTO toDto(Notification notification) {
        return NotificationResponseDTO.builder()
                .id(notification.getId())
                .bizType(notification.getBizType())
                .title(notification.getTitle())
                .content(notification.getContent())
                .relatedId(notification.getRelatedId())
                .isRead(notification.getIsRead())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}
