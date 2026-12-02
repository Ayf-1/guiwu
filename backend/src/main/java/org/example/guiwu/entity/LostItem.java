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
 * 失物 / 拾取信息。两种类型共用一张表，用 item_type 区分。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("lost_item")
public class LostItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** LOST 丢失 / FOUND 拾取 */
    private String itemType;

    private String title;

    private String description;

    private String category;

    private String area;

    private String location;

    /** 丢失或拾取发生的时间 */
    private LocalDateTime eventTime;

    /** 联系方式，仅发布者、管理员和认领通过后可见 */
    private String contact;

    private String coverUrl;

    /** 64 位图像指纹，P2 计算；封面变化时置空以触发重新匹配 */
    private Long imageHash;

    private String status;

    private Integer matchCount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
