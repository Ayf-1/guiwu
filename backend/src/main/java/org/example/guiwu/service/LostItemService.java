package org.example.guiwu.service;

import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.example.guiwu.DTO.command.AdminItemQuery;
import org.example.guiwu.DTO.command.ItemCreateCommandDTO;
import org.example.guiwu.DTO.command.ItemQuery;
import org.example.guiwu.DTO.response.ItemResponseDTO;
import org.example.guiwu.common.ItemConstants;
import org.example.guiwu.common.PageQuery;
import org.example.guiwu.common.PageResult;
import org.example.guiwu.entity.Claim;
import org.example.guiwu.entity.LostItem;
import org.example.guiwu.entity.User;
import org.example.guiwu.exception.BusinessException;
import org.example.guiwu.mapper.ClaimMapper;
import org.example.guiwu.mapper.LostItemMapper;
import org.example.guiwu.mapper.UserMapper;
import org.example.guiwu.util.ImageHashUtil;
import org.example.guiwu.util.JwtTokenUtil;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Slf4j
public class LostItemService {

    @Resource
    private LostItemMapper itemMapper;

    @Resource
    private UserMapper userMapper;

    @Resource
    private ClaimMapper claimMapper;

    @Resource
    private FileStorageService fileStorageService;

    @Resource
    private MatchService matchService;

    @Resource
    private NotificationService notificationService;

    @Resource
    private RedisCacheService redisCacheService;

    public ItemResponseDTO create(ItemCreateCommandDTO dto) {
        Long userId = JwtTokenUtil.requireCurrentUserId();
        validate(dto);

        // 防重复提交：同一用户 30 秒内相同类型 + 标题只允许发布一次。
        // Redis 不可用时 setIfAbsent 返回 true，不影响正常发布。
        String lockKey = "guiwu:publish:" + userId + ":"
                + DigestUtil.md5Hex(dto.getItemType() + "|" + dto.getTitle().trim());
        if (!redisCacheService.setIfAbsent(lockKey, "1", Duration.ofSeconds(30))) {
            throw new BusinessException("请勿重复提交");
        }

        LocalDateTime now = LocalDateTime.now();
        LostItem item = LostItem.builder()
                .userId(userId)
                .itemType(dto.getItemType())
                .title(dto.getTitle().trim())
                .description(dto.getDescription())
                .category(dto.getCategory())
                .area(dto.getArea())
                .location(dto.getLocation())
                .eventTime(dto.getEventTime())
                .contact(dto.getContact())
                .coverUrl(dto.getCoverUrl())
                .imageHash(computeImageHash(dto.getCoverUrl()))
                .status(ItemConstants.STATUS_PUBLISHED)
                .matchCount(0)
                .createdAt(now)
                .updatedAt(now)
                .build();
        itemMapper.insert(item);
        matchService.rematch(item, true);

        return toDto(item, findDisplayName(userId), true);
    }

    /**
     * 游客浏览的物品列表：只返回未完成且未下架的信息，联系方式一律隐藏。
     */
    public PageResult<ItemResponseDTO> page(ItemQuery query) {
        LambdaQueryWrapper<LostItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(LostItem::getStatus, ItemConstants.BROWSE_STATUSES);

        if (StringUtils.hasText(query.getItemType())) {
            if (!ItemConstants.TYPES.contains(query.getItemType())) {
                throw new BusinessException("信息类型不合法");
            }
            wrapper.eq(LostItem::getItemType, query.getItemType());
        }
        if (StringUtils.hasText(query.getCategory())) {
            wrapper.eq(LostItem::getCategory, query.getCategory());
        }
        if (StringUtils.hasText(query.getArea())) {
            wrapper.eq(LostItem::getArea, query.getArea());
        }
        if (StringUtils.hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(w -> w.like(LostItem::getTitle, keyword)
                    .or()
                    .like(LostItem::getDescription, keyword));
        }
        wrapper.orderByDesc(LostItem::getCreatedAt);

        Page<LostItem> page = itemMapper.selectPage(
                new Page<>(query.current(), query.size()), wrapper);
        Map<Long, String> names = loadDisplayNames(page.getRecords());
        List<ItemResponseDTO> records = page.getRecords().stream()
                .map(item -> toDto(item, names.getOrDefault(item.getUserId(), "已注销用户"), false))
                .toList();
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public ItemResponseDTO detail(Long id) {
        LostItem item = getExisting(id);
        Long viewerId = JwtTokenUtil.getCurrentUserIdOrNull();
        boolean owner = viewerId != null && viewerId.equals(item.getUserId());
        boolean admin = JwtTokenUtil.isAdmin();

        if (ItemConstants.STATUS_OFFLINE.equals(item.getStatus()) && !owner && !admin) {
            throw new BusinessException("信息不存在或已下架");
        }
        // 联系方式：本人、管理员，或认领已通过的申请人可见
        boolean includeContact = owner || admin || hasApprovedClaim(item.getId(), viewerId);
        return toDto(item, findDisplayName(item.getUserId()), includeContact);
    }

    /**
     * 我的发布：包含已下架、已完成的信息，联系方式可见。
     */
    public PageResult<ItemResponseDTO> myPage(PageQuery query) {
        Long userId = JwtTokenUtil.requireCurrentUserId();
        LambdaQueryWrapper<LostItem> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LostItem::getUserId, userId)
                .orderByDesc(LostItem::getCreatedAt);

        Page<LostItem> page = itemMapper.selectPage(
                new Page<>(query.current(), query.size()), wrapper);
        String displayName = findDisplayName(userId);
        List<ItemResponseDTO> records = page.getRecords().stream()
                .map(item -> toDto(item, displayName, true))
                .toList();
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 管理端物品列表：可查看全部状态和联系方式。
     */
    public PageResult<ItemResponseDTO> adminPage(AdminItemQuery query) {
        JwtTokenUtil.requireAdmin();

        LambdaQueryWrapper<LostItem> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getItemType())) {
            if (!ItemConstants.TYPES.contains(query.getItemType())) {
                throw new BusinessException("信息类型不合法");
            }
            wrapper.eq(LostItem::getItemType, query.getItemType());
        }
        if (StringUtils.hasText(query.getStatus())) {
            if (!ItemConstants.STATUSES.contains(query.getStatus())) {
                throw new BusinessException("物品状态不合法");
            }
            wrapper.eq(LostItem::getStatus, query.getStatus());
        }
        if (StringUtils.hasText(query.getCategory())) {
            wrapper.eq(LostItem::getCategory, query.getCategory());
        }
        if (StringUtils.hasText(query.getArea())) {
            wrapper.eq(LostItem::getArea, query.getArea());
        }
        if (StringUtils.hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(w -> w.like(LostItem::getTitle, keyword)
                    .or()
                    .like(LostItem::getDescription, keyword));
        }
        wrapper.orderByDesc(LostItem::getCreatedAt);

        Page<LostItem> page = itemMapper.selectPage(
                new Page<>(query.current(), query.size()), wrapper);
        Map<Long, String> names = loadDisplayNames(page.getRecords());
        List<ItemResponseDTO> records = page.getRecords().stream()
                .map(item -> toDto(item, names.getOrDefault(item.getUserId(), "已注销用户"), true))
                .toList();
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 管理员下架：允许强制关闭进行中的认领，再清理待处理匹配。
     */
    public void adminOffline(Long id) {
        JwtTokenUtil.requireAdmin();
        LostItem item = getExisting(id);
        if (ItemConstants.STATUS_OFFLINE.equals(item.getStatus())) {
            throw new BusinessException("该信息已下架");
        }

        LocalDateTime now = LocalDateTime.now();
        List<Claim> activeClaims = claimMapper.selectList(new LambdaQueryWrapper<Claim>()
                .eq(Claim::getItemId, id)
                .in(Claim::getStatus, ItemConstants.ACTIVE_CLAIM_STATUSES));
        for (Claim claim : activeClaims) {
            claimMapper.update(null, new LambdaUpdateWrapper<Claim>()
                    .eq(Claim::getId, claim.getId())
                    .in(Claim::getStatus, ItemConstants.ACTIVE_CLAIM_STATUSES)
                    .set(Claim::getStatus, ItemConstants.CLAIM_REJECTED)
                    .set(Claim::getActiveKey, null)
                    .set(Claim::getHandledAt, now));
            notificationService.create(claim.getApplicantId(), "CLAIM_RESULT", "认领已关闭",
                    "「" + item.getTitle() + "」已被管理员下架，本次认领已关闭", id);
        }

        item.setStatus(ItemConstants.STATUS_OFFLINE);
        item.setUpdatedAt(now);
        itemMapper.updateById(item);
        matchService.removePendingFor(item);
    }

    /**
     * 管理员恢复已下架的信息，并重新计算匹配。
     */
    public void adminRestore(Long id) {
        JwtTokenUtil.requireAdmin();
        LostItem item = getExisting(id);
        if (!ItemConstants.STATUS_OFFLINE.equals(item.getStatus())) {
            throw new BusinessException("只有已下架的信息才能恢复");
        }
        item.setStatus(ItemConstants.STATUS_PUBLISHED);
        item.setUpdatedAt(LocalDateTime.now());
        itemMapper.updateById(item);
        matchService.rematch(item, false);
    }

    public ItemResponseDTO update(Long id, ItemCreateCommandDTO dto) {
        Long userId = JwtTokenUtil.requireCurrentUserId();
        LostItem item = getExisting(id);
        boolean admin = JwtTokenUtil.isAdmin();
        if (!userId.equals(item.getUserId()) && !admin) {
            throw new BusinessException("无权修改他人的信息");
        }
        if (!ItemConstants.STATUS_PUBLISHED.equals(item.getStatus())) {
            throw new BusinessException("当前状态不可编辑");
        }
        validate(dto);

        // 封面变化或首次计算时更新图像指纹
        Long imageHash = item.getImageHash();
        if (!Objects.equals(item.getCoverUrl(), dto.getCoverUrl()) || imageHash == null) {
            imageHash = computeImageHash(dto.getCoverUrl());
        }

        // updateById 默认忽略 null，显式 set 才能把描述、封面等字段清空
        LocalDateTime now = LocalDateTime.now();
        LambdaUpdateWrapper<LostItem> update = new LambdaUpdateWrapper<>();
        update.eq(LostItem::getId, item.getId())
                .set(LostItem::getItemType, dto.getItemType())
                .set(LostItem::getTitle, dto.getTitle().trim())
                .set(LostItem::getDescription, dto.getDescription())
                .set(LostItem::getCategory, dto.getCategory())
                .set(LostItem::getArea, dto.getArea())
                .set(LostItem::getLocation, dto.getLocation())
                .set(LostItem::getEventTime, dto.getEventTime())
                .set(LostItem::getContact, dto.getContact())
                .set(LostItem::getCoverUrl, dto.getCoverUrl())
                .set(LostItem::getImageHash, imageHash)
                .set(LostItem::getUpdatedAt, now);
        itemMapper.update(null, update);

        item.setItemType(dto.getItemType());
        item.setTitle(dto.getTitle().trim());
        item.setDescription(dto.getDescription());
        item.setCategory(dto.getCategory());
        item.setArea(dto.getArea());
        item.setLocation(dto.getLocation());
        item.setEventTime(dto.getEventTime());
        item.setContact(dto.getContact());
        item.setCoverUrl(dto.getCoverUrl());
        item.setImageHash(imageHash);
        item.setUpdatedAt(now);
        // 编辑后重新计算匹配，但不再次发送通知，避免反复打扰
        matchService.rematch(item, false);
        return toDto(item, findDisplayName(item.getUserId()), true);
    }

    public void offline(Long id) {
        Long userId = JwtTokenUtil.requireCurrentUserId();
        LostItem item = getExisting(id);
        boolean admin = JwtTokenUtil.isAdmin();
        if (!userId.equals(item.getUserId()) && !admin) {
            throw new BusinessException("无权下架他人的信息");
        }
        if (ItemConstants.STATUS_OFFLINE.equals(item.getStatus())) {
            throw new BusinessException("该信息已下架");
        }
        Long activeClaims = claimMapper.selectCount(new LambdaQueryWrapper<Claim>()
                .eq(Claim::getItemId, id)
                .in(Claim::getStatus, ItemConstants.ACTIVE_CLAIM_STATUSES));
        if (activeClaims != null && activeClaims > 0) {
            throw new BusinessException("该信息有进行中的认领，暂不能下架");
        }
        item.setStatus(ItemConstants.STATUS_OFFLINE);
        item.setUpdatedAt(LocalDateTime.now());
        itemMapper.updateById(item);
        matchService.removePendingFor(item);
    }

    private void validate(ItemCreateCommandDTO dto) {
        if (!ItemConstants.TYPES.contains(dto.getItemType())) {
            throw new BusinessException("信息类型不合法");
        }
        if (!ItemConstants.CATEGORIES.contains(dto.getCategory())) {
            throw new BusinessException("物品分类不合法");
        }
        if (StringUtils.hasText(dto.getArea()) && !ItemConstants.AREAS.contains(dto.getArea())) {
            throw new BusinessException("区域不合法");
        }
    }

    /**
     * 申请人是否已有通过或完成的认领，用于放开联系方式。
     */
    private boolean hasApprovedClaim(Long itemId, Long viewerId) {
        if (viewerId == null) {
            return false;
        }
        Long count = claimMapper.selectCount(new LambdaQueryWrapper<Claim>()
                .eq(Claim::getItemId, itemId)
                .eq(Claim::getApplicantId, viewerId)
                .in(Claim::getStatus, List.of(
                        ItemConstants.CLAIM_APPROVED, ItemConstants.CLAIM_COMPLETED)));
        return count != null && count > 0;
    }

    /**
     * 图片指纹计算失败不阻断发布，只记录日志并留空。
     */
    private Long computeImageHash(String coverUrl) {
        Path path = fileStorageService.resolve(coverUrl);
        if (path == null) {
            return null;
        }
        try {
            return ImageHashUtil.hash(path);
        } catch (Exception e) {
            log.warn("计算图片指纹失败：{}", coverUrl, e);
            return null;
        }
    }

    private LostItem getExisting(Long id) {
        LostItem item = itemMapper.selectById(id);
        if (item == null) {
            throw new BusinessException("信息不存在");
        }
        return item;
    }

    private String findDisplayName(Long userId) {
        User user = userMapper.selectById(userId);
        return user == null ? "已注销用户" : user.getDisplayName();
    }

    private Map<Long, String> loadDisplayNames(Collection<LostItem> items) {
        List<Long> userIds = items.stream()
                .map(LostItem::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getDisplayName, (a, b) -> a));
    }

    private ItemResponseDTO toDto(LostItem item, String publisherName, boolean includeContact) {
        return ItemResponseDTO.builder()
                .id(item.getId())
                .publisherId(item.getUserId())
                .publisherName(publisherName)
                .itemType(item.getItemType())
                .title(item.getTitle())
                .description(item.getDescription())
                .category(item.getCategory())
                .area(item.getArea())
                .location(item.getLocation())
                .eventTime(item.getEventTime())
                .contact(includeContact ? item.getContact() : null)
                .coverUrl(item.getCoverUrl())
                .status(item.getStatus())
                .matchCount(item.getMatchCount())
                .createdAt(item.getCreatedAt())
                .updatedAt(item.getUpdatedAt())
                .build();
    }
}
