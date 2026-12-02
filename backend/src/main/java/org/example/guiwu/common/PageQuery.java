package org.example.guiwu.common;

import lombok.Data;

/**
 * 统一分页参数。
 * 兼容前端不同页面使用过的 currentPage / current / pageNum、size / pageSize。
 */
@Data
public class PageQuery {
    private Integer currentPage;
    private Integer current;
    private Integer pageNum;
    private Integer size;
    private Integer pageSize;

    public long current() {
        Integer value = firstNonNull(currentPage, current, pageNum);
        return value == null || value < 1 ? 1L : value;
    }

    public long size() {
        Integer value = firstNonNull(size, pageSize);
        if (value == null || value < 1) {
            return 10L;
        }
        return Math.min(value, 100);
    }

    private Integer firstNonNull(Integer... values) {
        for (Integer value : values) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }
}
