package org.example.guiwu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.guiwu.DTO.command.ClaimCreateCommandDTO;
import org.example.guiwu.DTO.command.ClaimQuery;
import org.example.guiwu.DTO.response.ClaimResponseDTO;
import org.example.guiwu.common.ItemConstants;
import org.example.guiwu.common.PageQuery;
import org.example.guiwu.common.PageResult;
import org.example.guiwu.entity.Claim;
import org.example.guiwu.entity.ItemMatch;
import org.example.guiwu.entity.LostItem;
import org.example.guiwu.entity.User;
import org.example.guiwu.exception.BusinessException;
import org.example.guiwu.mapper.ClaimMapper;
import org.example.guiwu.mapper.ItemMatchMapper;
import org.example.guiwu.mapper.LostItemMapper;
import org.example.guiwu.mapper.UserMapper;
import org.example.guiwu.util.JwtTokenUtil;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 认领状态机：PENDING → APPROVED / REJECTED → COMPLETED。
 *
 * <p>同一物品同时只允许一笔进行中的认领，由 (item_id, active_key) 唯一索引兜底；
 * 状态流转使用带原状态条件的 UPDATE，避免重复点击或并发导致状态被覆盖。</p>
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ClaimService {

    private static final String MATCH_CONFIRMED = "CONFIRMED";

    private final ClaimMapper claimMapper;
    private final LostItemMapper itemMapper;
    private final ItemMatchMapper matchMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;
    private final RedisCacheService redisCacheService;

    @Transactional(rollbackFor = Exception.class)
    public ClaimResponseDTO create(ClaimCreateCommandDTO dto) {
        Long applicantId = JwtTokenUtil.requireCurrentUserId();
        LostItem item = itemMapper.selectById(dto.getItemId());
        if (item == null) {
            throw new BusinessException("信息不存在");
        }
        if (applicantId.equals(item.getUserId())) {
            throw new BusinessException("不能认领自己发布的信息");
        }
        if (ItemConstants.STATUS_CLAIMING.equals(item.getStatus())) {
            throw new BusinessException("该物品已有进行中的认领");
        }
        if (!ItemConstants.STATUS_PUBLISHED.equals(item.getStatus())) {
            throw new BusinessException("当前状态不可认领");
        }

        if (dto.getMatchId() != null) {
            validateMatch(dto.getMatchId(), item.getId(), applicantId);
        }

        Long activeCount = claimMapper.selectCount(new LambdaQueryWrapper<Claim>()
                .eq(Claim::getItemId, item.getId())
                .in(Claim::getStatus, ItemConstants.ACTIVE_CLAIM_STATUSES));
        if (activeCount != null && activeCount > 0) {
            throw new BusinessException("该物品已有进行中的认领");
        }

        // 防连点：同一用户 5 秒内对同一物品只允许提交一次，Redis 不可用时自动放行
        String lockKey = "guiwu:claim:create:" + applicantId + ":" + item.getId();
        if (!redisCacheService.setIfAbsent(lockKey, "1", Duration.ofSeconds(5))) {
            throw new BusinessException("操作太频繁，请稍后再试");
        }

        LocalDateTime now = LocalDateTime.now();
        Claim claim = Claim.builder()
                .itemId(item.getId())
                .matchId(dto.getMatchId())
                .applicantId(applicantId)
                .ownerId(item.getUserId())
                .message(dto.getMessage())
                .status(ItemConstants.CLAIM_PENDING)
                .activeKey(item.getId())
                .createdAt(now)
                .build();
        try {
            claimMapper.insert(claim);
        } catch (DuplicateKeyException e) {
            throw new BusinessException("该物品已有进行中的认领");
        }

        String applicantName = findDisplayName(applicantId);
        notificationService.create(item.getUserId(), "CLAIM", "收到新的认领申请",
                "「" + item.getTitle() + "」收到来自 " + applicantName + " 的认领申请",
                item.getId());

        return toDto(claim, item, loadUsers(List.of(claim)), applicantId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void approve(Long claimId) {
        Long userId = JwtTokenUtil.requireCurrentUserId();
        Claim claim = getExisting(claimId);
        checkOwnerOrAdmin(claim, userId);
        if (!ItemConstants.CLAIM_PENDING.equals(claim.getStatus())) {
            throw new BusinessException("该认领申请已处理");
        }

        LostItem item = itemMapper.selectById(claim.getItemId());
        if (item == null) {
            throw new BusinessException("物品不存在");
        }
        if (!ItemConstants.STATUS_PUBLISHED.equals(item.getStatus())) {
            throw new BusinessException("物品当前状态不可同意认领");
        }

        LocalDateTime now = LocalDateTime.now();
        int updated = claimMapper.update(null, new LambdaUpdateWrapper<Claim>()
                .eq(Claim::getId, claimId)
                .eq(Claim::getStatus, ItemConstants.CLAIM_PENDING)
                .set(Claim::getStatus, ItemConstants.CLAIM_APPROVED)
                .set(Claim::getHandledAt, now));
        if (updated == 0) {
            throw new BusinessException("认领状态已变化，请刷新后重试");
        }

        itemMapper.update(null, new LambdaUpdateWrapper<LostItem>()
                .eq(LostItem::getId, item.getId())
                .set(LostItem::getStatus, ItemConstants.STATUS_CLAIMING)
                .set(LostItem::getUpdatedAt, now));

        if (claim.getMatchId() != null) {
            matchMapper.update(null, new LambdaUpdateWrapper<ItemMatch>()
                    .eq(ItemMatch::getId, claim.getMatchId())
                    .set(ItemMatch::getStatus, MATCH_CONFIRMED));
        }

        notificationService.create(claim.getApplicantId(), "CLAIM_RESULT", "认领申请已通过",
                "「" + item.getTitle() + "」的发布者已同意你的认领，请在物品详情查看联系方式",
                item.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void reject(Long claimId) {
        Long userId = JwtTokenUtil.requireCurrentUserId();
        Claim claim = getExisting(claimId);
        checkOwnerOrAdmin(claim, userId);
        if (!ItemConstants.CLAIM_PENDING.equals(claim.getStatus())) {
            throw new BusinessException("该认领申请已处理");
        }

        int updated = claimMapper.update(null, new LambdaUpdateWrapper<Claim>()
                .eq(Claim::getId, claimId)
                .eq(Claim::getStatus, ItemConstants.CLAIM_PENDING)
                .set(Claim::getStatus, ItemConstants.CLAIM_REJECTED)
                .set(Claim::getActiveKey, null)
                .set(Claim::getHandledAt, LocalDateTime.now()));
        if (updated == 0) {
            throw new BusinessException("认领状态已变化，请刷新后重试");
        }

        LostItem item = itemMapper.selectById(claim.getItemId());
        String title = item == null ? "该物品" : item.getTitle();
        notificationService.create(claim.getApplicantId(), "CLAIM_RESULT", "认领申请未通过",
                "「" + title + "」的发布者没有通过你的认领申请", claim.getItemId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void complete(Long claimId) {
        Long userId = JwtTokenUtil.requireCurrentUserId();
        Claim claim = getExisting(claimId);
        checkOwnerOrAdmin(claim, userId);
        if (!ItemConstants.CLAIM_APPROVED.equals(claim.getStatus())) {
            throw new BusinessException("只有已同意的认领才能标记完成");
        }

        LocalDateTime now = LocalDateTime.now();
        int updated = claimMapper.update(null, new LambdaUpdateWrapper<Claim>()
                .eq(Claim::getId, claimId)
                .eq(Claim::getStatus, ItemConstants.CLAIM_APPROVED)
                .set(Claim::getStatus, ItemConstants.CLAIM_COMPLETED)
                .set(Claim::getActiveKey, null)
                .set(Claim::getHandledAt, now));
        if (updated == 0) {
            throw new BusinessException("认领状态已变化，请刷新后重试");
        }

        LostItem item = itemMapper.selectById(claim.getItemId());
        if (item == null) {
            throw new BusinessException("物品不存在");
        }
        itemMapper.update(null, new LambdaUpdateWrapper<LostItem>()
                .eq(LostItem::getId, item.getId())
                .set(LostItem::getStatus, ItemConstants.STATUS_COMPLETED)
                .set(LostItem::getUpdatedAt, now));

        // 从匹配记录发起的认领，完成后把对方物品也置为已完成
        if (claim.getMatchId() != null) {
            ItemMatch match = matchMapper.selectById(claim.getMatchId());
            if (match != null) {
                Long counterpartId = match.getLostItemId().equals(item.getId())
                        ? match.getFoundItemId()
                        : match.getLostItemId();
                itemMapper.update(null, new LambdaUpdateWrapper<LostItem>()
                        .eq(LostItem::getId, counterpartId)
                        .set(LostItem::getStatus, ItemConstants.STATUS_COMPLETED)
                        .set(LostItem::getUpdatedAt, now));
                matchMapper.update(null, new LambdaUpdateWrapper<ItemMatch>()
                        .eq(ItemMatch::getId, match.getId())
                        .set(ItemMatch::getStatus, MATCH_CONFIRMED));
            }
        }

        notificationService.create(claim.getApplicantId(), "CLAIM_RESULT", "认领已完成",
                "「" + item.getTitle() + "」的认领已经完成，感谢使用归物", item.getId());
    }

    public PageResult<ClaimResponseDTO> myPage(PageQuery query) {
        Long userId = JwtTokenUtil.requireCurrentUserId();
        return page(query, new LambdaQueryWrapper<Claim>()
                .eq(Claim::getApplicantId, userId)
                .orderByDesc(Claim::getCreatedAt), userId);
    }

    public PageResult<ClaimResponseDTO> receivedPage(PageQuery query) {
        Long userId = JwtTokenUtil.requireCurrentUserId();
        return page(query, new LambdaQueryWrapper<Claim>()
                .eq(Claim::getOwnerId, userId)
                .orderByDesc(Claim::getCreatedAt), userId);
    }

    /**
     * 管理端认领列表，可按状态筛选。
     */
    public PageResult<ClaimResponseDTO> adminPage(ClaimQuery query) {
        Long userId = JwtTokenUtil.requireCurrentUserId();
        JwtTokenUtil.requireAdmin();

        LambdaQueryWrapper<Claim> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getStatus())) {
            if (!ItemConstants.CLAIM_STATUSES.contains(query.getStatus())) {
                throw new BusinessException("认领状态不合法");
            }
            wrapper.eq(Claim::getStatus, query.getStatus());
        }
        wrapper.orderByDesc(Claim::getCreatedAt);
        return page(query, wrapper, userId);
    }

    /**
     * 当前用户对某个物品的最新一笔认领，用于详情页展示申请状态。
     */
    public ClaimResponseDTO getMyClaimForItem(Long itemId) {
        Long userId = JwtTokenUtil.requireCurrentUserId();
        Claim claim = claimMapper.selectOne(new LambdaQueryWrapper<Claim>()
                .eq(Claim::getItemId, itemId)
                .eq(Claim::getApplicantId, userId)
                .orderByDesc(Claim::getCreatedAt)
                .last("LIMIT 1"));
        if (claim == null) {
            return null;
        }
        LostItem item = itemMapper.selectById(claim.getItemId());
        return toDto(claim, item, loadUsers(List.of(claim)), userId);
    }

    private PageResult<ClaimResponseDTO> page(PageQuery query, LambdaQueryWrapper<Claim> wrapper,
                                              Long viewerId) {
        Page<Claim> page = claimMapper.selectPage(
                new Page<>(query.current(), query.size()), wrapper);
        if (page.getRecords().isEmpty()) {
            return PageResult.of(List.of(), page.getTotal(), page.getCurrent(), page.getSize());
        }

        Map<Long, LostItem> items = loadItems(page.getRecords());
        Map<Long, User> users = loadUsers(page.getRecords());
        List<ClaimResponseDTO> records = page.getRecords().stream()
                .map(claim -> toDto(claim, items.get(claim.getItemId()), users, viewerId))
                .filter(Objects::nonNull)
                .toList();
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private void validateMatch(Long matchId, Long itemId, Long applicantId) {
        ItemMatch match = matchMapper.selectById(matchId);
        if (match == null || "IGNORED".equals(match.getStatus())) {
            throw new BusinessException("匹配记录不存在");
        }
        Long counterpartId;
        if (match.getFoundItemId().equals(itemId)) {
            counterpartId = match.getLostItemId();
        } else if (match.getLostItemId().equals(itemId)) {
            counterpartId = match.getFoundItemId();
        } else {
            throw new BusinessException("匹配记录与物品不匹配");
        }

        LostItem counterpart = itemMapper.selectById(counterpartId);
        if (counterpart == null || !applicantId.equals(counterpart.getUserId())) {
            throw new BusinessException("无权基于该匹配发起认领");
        }
    }

    private Claim getExisting(Long claimId) {
        Claim claim = claimMapper.selectById(claimId);
        if (claim == null) {
            throw new BusinessException("认领申请不存在");
        }
        return claim;
    }

    private void checkOwnerOrAdmin(Claim claim, Long userId) {
        if (!userId.equals(claim.getOwnerId()) && !JwtTokenUtil.isAdmin()) {
            throw new BusinessException("无权处理该认领申请");
        }
    }

    private String findDisplayName(Long userId) {
        User user = userMapper.selectById(userId);
        return user == null ? "已注销用户" : user.getDisplayName();
    }

    private Map<Long, LostItem> loadItems(Collection<Claim> claims) {
        List<Long> itemIds = claims.stream()
                .map(Claim::getItemId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (itemIds.isEmpty()) {
            return Map.of();
        }
        return itemMapper.selectBatchIds(itemIds).stream()
                .collect(Collectors.toMap(LostItem::getId, Function.identity(), (a, b) -> a));
    }

    private Map<Long, User> loadUsers(Collection<Claim> claims) {
        List<Long> userIds = claims.stream()
                .flatMap(claim -> java.util.stream.Stream.of(claim.getApplicantId(), claim.getOwnerId()))
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));
    }

    private ClaimResponseDTO toDto(Claim claim, LostItem item, Map<Long, User> users, Long viewerId) {
        if (item == null) {
            return null;
        }
        User applicant = users.get(claim.getApplicantId());
        User owner = users.get(claim.getOwnerId());
        boolean isOwner = viewerId.equals(claim.getOwnerId());
        boolean isApplicant = viewerId.equals(claim.getApplicantId());
        boolean isAdmin = JwtTokenUtil.isAdmin();
        boolean contactVisible = isOwner || isAdmin
                || (isApplicant && (ItemConstants.CLAIM_APPROVED.equals(claim.getStatus())
                || ItemConstants.CLAIM_COMPLETED.equals(claim.getStatus())));
        String viewerRole = isOwner ? "OWNER" : isApplicant ? "APPLICANT" : isAdmin ? "ADMIN" : "OTHER";

        return ClaimResponseDTO.builder()
                .id(claim.getId())
                .itemId(item.getId())
                .itemTitle(item.getTitle())
                .itemType(item.getItemType())
                .itemCoverUrl(item.getCoverUrl())
                .matchId(claim.getMatchId())
                .applicantId(claim.getApplicantId())
                .applicantName(applicant == null ? "已注销用户" : applicant.getDisplayName())
                .ownerId(claim.getOwnerId())
                .ownerName(owner == null ? "已注销用户" : owner.getDisplayName())
                .message(claim.getMessage())
                .status(claim.getStatus())
                .viewerRole(viewerRole)
                .contact(contactVisible ? item.getContact() : null)
                .createdAt(claim.getCreatedAt())
                .handledAt(claim.getHandledAt())
                .build();
    }
}
