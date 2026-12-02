package org.example.guiwu.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 认领单。active_key 在进行中等于 item_id，结束后置 NULL；
 * 配合唯一索引 (item_id, active_key) 保证同一物品只有一笔进行中的认领。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("claim")
public class Claim {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long itemId;

    private Long matchId;

    private Long applicantId;

    private Long ownerId;

    private String message;

    /** PENDING / APPROVED / REJECTED / COMPLETED */
    private String status;

    private Long activeKey;

    private LocalDateTime createdAt;

    private LocalDateTime handledAt;
}
