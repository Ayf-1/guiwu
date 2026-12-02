package org.example.guiwu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 匹配记录。lost_item_id 固定存“丢失”一侧，found_item_id 固定存“拾取”一侧。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("item_match")
public class ItemMatch {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long lostItemId;

    private Long foundItemId;

    private BigDecimal score;

    private BigDecimal imageScore;

    private BigDecimal textScore;

    /** PENDING / CONFIRMED / IGNORED */
    private String status;

    private LocalDateTime createdAt;
}
