package org.example.guiwu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.guiwu.DTO.response.MatchResponseDTO;
import org.example.guiwu.common.ItemConstants;
import org.example.guiwu.entity.ItemMatch;
import org.example.guiwu.entity.LostItem;
import org.example.guiwu.entity.User;
import org.example.guiwu.exception.BusinessException;
import org.example.guiwu.mapper.ItemMatchMapper;
import org.example.guiwu.mapper.LostItemMapper;
import org.example.guiwu.mapper.UserMapper;
import org.example.guiwu.service.match.ItemMatchScorer;
import org.example.guiwu.service.match.MatchScore;
import org.example.guiwu.util.JwtTokenUtil;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 匹配主流程：候选池裁剪 → 打分 → 落库 → 维护 match_count → 发站内通知。
 *
 * <p>候选池只取“相反类型 + 未完成 + 近 180 天 + 不同发布人”，最多 500 条，
 * 因此可以同步完成，不需要消息队列。</p>
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class MatchService {

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_IGNORED = "IGNORED";
    private static final int CANDIDATE_LIMIT = 500;
    private static final int MATCH_DISPLAY_LIMIT = 20;

    private final LostItemMapper itemMapper;
    private final ItemMatchMapper matchMapper;
    private final UserMapper userMapper;
    private final NotificationService notificationService;

    /**
     * 重新计算一条信息的匹配关系。发布时 notify=true，编辑时传 false 避免重复打扰。
     */
    public void rematch(LostItem item, boolean notify) {
        if (!ItemConstants.STATUS_PUBLISHED.equals(item.getStatus())
                && !ItemConstants.STATUS_CLAIMING.equals(item.getStatus())) {
            return;
        }

        Set<Long> affectedItemIds = new HashSet<>();
        affectedItemIds.add(item.getId());
        // 旧的 PENDING 匹配先删除，避免编辑后残留过期结果
        affectedItemIds.addAll(deletePendingMatches(item.getId()));

        List<LostItem> candidates = findCandidates(item);
        Map<Long, LostItem> candidateMap = candidates.stream()
                .collect(Collectors.toMap(LostItem::getId, Function.identity(), (a, b) -> a));

        List<ItemMatch> created = new ArrayList<>();
        for (LostItem candidate : candidates) {
            MatchScore score = score(item, candidate);
            if (!ItemMatchScorer.isCandidate(score)) {
                continue;
            }
            ItemMatch match = buildMatch(item, candidate, score);
            try {
                matchMapper.insert(match);
                created.add(match);
                affectedItemIds.add(candidate.getId());
            } catch (DuplicateKeyException e) {
                log.debug("匹配记录已存在，跳过：{}", match);
            }
        }

        refreshMatchCounts(affectedItemIds);

        if (notify && !created.isEmpty()) {
            notifyMatches(item, created, candidateMap);
        }
    }

    /**
     * 下架时清理未处理的匹配，并同步更新对方的匹配数。
     */
    public void removePendingFor(LostItem item) {
        Set<Long> affectedItemIds = new HashSet<>();
        affectedItemIds.add(item.getId());
        affectedItemIds.addAll(deletePendingMatches(item.getId()));
        refreshMatchCounts(affectedItemIds);
    }

    /**
     * 查询某条信息的匹配结果，仅发布者或管理员可见。
     */
    public List<MatchResponseDTO> listForItem(Long itemId) {
        Long viewerId = JwtTokenUtil.requireCurrentUserId();
        LostItem item = itemMapper.selectById(itemId);
        if (item == null) {
            throw new BusinessException("信息不存在");
        }
        if (!viewerId.equals(item.getUserId()) && !JwtTokenUtil.isAdmin()) {
            throw new BusinessException("无权查看匹配结果");
        }

        List<ItemMatch> matches = matchMapper.selectList(new LambdaQueryWrapper<ItemMatch>()
                .ne(ItemMatch::getStatus, STATUS_IGNORED)
                .and(w -> w.eq(ItemMatch::getLostItemId, itemId)
                        .or()
                        .eq(ItemMatch::getFoundItemId, itemId))
                .orderByDesc(ItemMatch::getScore)
                .last("LIMIT " + MATCH_DISPLAY_LIMIT));
        if (matches.isEmpty()) {
            return List.of();
        }

        Set<Long> counterpartIds = matches.stream()
                .map(match -> counterpartId(match, itemId))
                .collect(Collectors.toSet());
        Map<Long, LostItem> counterparts = itemMapper.selectBatchIds(counterpartIds).stream()
                .collect(Collectors.toMap(LostItem::getId, Function.identity(), (a, b) -> a));
        Map<Long, User> users = loadUsers(counterparts.values());

        return matches.stream()
                .map(match -> toDto(match, itemId, counterparts, users))
                .filter(Objects::nonNull)
                .toList();
    }

    private List<LostItem> findCandidates(LostItem item) {
        String oppositeType = ItemConstants.TYPE_LOST.equals(item.getItemType())
                ? ItemConstants.TYPE_FOUND
                : ItemConstants.TYPE_LOST;

        return itemMapper.selectList(new LambdaQueryWrapper<LostItem>()
                .eq(LostItem::getItemType, oppositeType)
                .in(LostItem::getStatus, ItemConstants.BROWSE_STATUSES)
                .ne(LostItem::getUserId, item.getUserId())
                .ge(LostItem::getCreatedAt, LocalDateTime.now().minusDays(180))
                .orderByDesc(LostItem::getCreatedAt)
                .last("LIMIT " + CANDIDATE_LIMIT));
    }

    private MatchScore score(LostItem a, LostItem b) {
        return ItemMatchScorer.score(
                a.getImageHash(), b.getImageHash(),
                buildText(a), buildText(b),
                a.getCategory(), b.getCategory(),
                a.getArea(), b.getArea(),
                a.getEventTime(), b.getEventTime());
    }

    private String buildText(LostItem item) {
        String description = StringUtils.hasText(item.getDescription()) ? item.getDescription() : "";
        return item.getTitle() + " " + description;
    }

    private ItemMatch buildMatch(LostItem source, LostItem candidate, MatchScore score) {
        boolean sourceIsLost = ItemConstants.TYPE_LOST.equals(source.getItemType());
        return ItemMatch.builder()
                .lostItemId(sourceIsLost ? source.getId() : candidate.getId())
                .foundItemId(sourceIsLost ? candidate.getId() : source.getId())
                .score(toDecimal(score.total()))
                .imageScore(score.image() == null ? null : toDecimal(score.image()))
                .textScore(toDecimal(score.text()))
                .status(STATUS_PENDING)
                .createdAt(LocalDateTime.now())
                .build();
    }

    private Set<Long> deletePendingMatches(Long itemId) {
        List<ItemMatch> pending = matchMapper.selectList(new LambdaQueryWrapper<ItemMatch>()
                .eq(ItemMatch::getStatus, STATUS_PENDING)
                .and(w -> w.eq(ItemMatch::getLostItemId, itemId)
                        .or()
                        .eq(ItemMatch::getFoundItemId, itemId)));
        if (pending.isEmpty()) {
            return Set.of();
        }
        matchMapper.delete(new LambdaQueryWrapper<ItemMatch>()
                .in(ItemMatch::getId, pending.stream().map(ItemMatch::getId).toList()));
        return pending.stream()
                .map(match -> counterpartId(match, itemId))
                .collect(Collectors.toSet());
    }

    /**
     * 按数据库真实记录重算 match_count，避免多次编辑或下架后计数漂移。
     */
    private void refreshMatchCounts(Collection<Long> itemIds) {
        for (Long itemId : itemIds) {
            if (itemId == null) {
                continue;
            }
            long count = matchMapper.selectCount(new LambdaQueryWrapper<ItemMatch>()
                    .ne(ItemMatch::getStatus, STATUS_IGNORED)
                    .and(w -> w.eq(ItemMatch::getLostItemId, itemId)
                            .or()
                            .eq(ItemMatch::getFoundItemId, itemId)));
            itemMapper.update(null, new LambdaUpdateWrapper<LostItem>()
                    .eq(LostItem::getId, itemId)
                    .set(LostItem::getMatchCount, (int) count));
        }
    }

    private void notifyMatches(LostItem source, List<ItemMatch> matches,
                               Map<Long, LostItem> candidateMap) {
        notificationService.create(source.getUserId(), "MATCH",
                "发现 " + matches.size() + " 条可能的匹配",
                "你发布的「" + source.getTitle() + "」有新的匹配信息，点击查看",
                source.getId());

        Set<Long> notifiedUsers = new HashSet<>();
        notifiedUsers.add(source.getUserId());
        for (ItemMatch match : matches) {
            LostItem counterpart = candidateMap.get(counterpartId(match, source.getId()));
            if (counterpart == null || !notifiedUsers.add(counterpart.getUserId())) {
                continue;
            }
            notificationService.create(counterpart.getUserId(), "MATCH",
                    "有人发布了可能与你相关的信息",
                    "「" + counterpart.getTitle() + "」可能出现匹配，点击查看",
                    counterpart.getId());
        }
    }

    private Long counterpartId(ItemMatch match, Long itemId) {
        return itemId.equals(match.getLostItemId()) ? match.getFoundItemId() : match.getLostItemId();
    }

    private Map<Long, User> loadUsers(Collection<LostItem> items) {
        List<Long> userIds = items.stream()
                .map(LostItem::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));
    }

    private MatchResponseDTO toDto(ItemMatch match, Long itemId,
                                   Map<Long, LostItem> counterparts, Map<Long, User> users) {
        LostItem counterpart = counterparts.get(counterpartId(match, itemId));
        if (counterpart == null) {
            return null;
        }
        User publisher = users.get(counterpart.getUserId());
        return MatchResponseDTO.builder()
                .id(match.getId())
                .itemId(counterpart.getId())
                .itemType(counterpart.getItemType())
                .title(counterpart.getTitle())
                .coverUrl(counterpart.getCoverUrl())
                .category(counterpart.getCategory())
                .area(counterpart.getArea())
                .location(counterpart.getLocation())
                .eventTime(counterpart.getEventTime())
                .publisherName(publisher == null ? "已注销用户" : publisher.getDisplayName())
                .score(match.getScore())
                .imageScore(match.getImageScore())
                .textScore(match.getTextScore())
                .status(match.getStatus())
                .createdAt(match.getCreatedAt())
                .build();
    }

    private BigDecimal toDecimal(double value) {
        return BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_UP);
    }
}
