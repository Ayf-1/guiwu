package org.example.guiwu.common;

import java.util.List;
import java.util.Set;

/**
 * 物品相关的固定取值。当前阶段用常量维护，避免为几个下拉选项单独建表。
 */
public final class ItemConstants {

    private ItemConstants() {
    }

    public static final String TYPE_LOST = "LOST";
    public static final String TYPE_FOUND = "FOUND";

    public static final String STATUS_PUBLISHED = "PUBLISHED";
    public static final String STATUS_CLAIMING = "CLAIMING";
    public static final String STATUS_COMPLETED = "COMPLETED";
    public static final String STATUS_OFFLINE = "OFFLINE";

    public static final Set<String> TYPES = Set.of(TYPE_LOST, TYPE_FOUND);

    public static final Set<String> CATEGORIES = Set.of(
            "证件卡类", "电子产品", "钥匙", "书籍资料", "衣物饰品", "运动器材", "其他");

    public static final Set<String> AREAS = Set.of(
            "教学楼", "图书馆", "食堂", "宿舍区", "操场", "其他");

    public static final String CLAIM_PENDING = "PENDING";
    public static final String CLAIM_APPROVED = "APPROVED";
    public static final String CLAIM_REJECTED = "REJECTED";
    public static final String CLAIM_COMPLETED = "COMPLETED";

    /** 进行中的认领状态，用于唯一索引和状态校验 */
    public static final List<String> ACTIVE_CLAIM_STATUSES =
            List.of(CLAIM_PENDING, CLAIM_APPROVED);

    /** 游客可见的状态 */
    public static final List<String> BROWSE_STATUSES =
            List.of(STATUS_PUBLISHED, STATUS_CLAIMING);

    public static final Set<String> STATUSES = Set.of(
            STATUS_PUBLISHED, STATUS_CLAIMING, STATUS_COMPLETED, STATUS_OFFLINE);

    public static final Set<String> CLAIM_STATUSES = Set.of(
            CLAIM_PENDING, CLAIM_APPROVED, CLAIM_REJECTED, CLAIM_COMPLETED);
}
