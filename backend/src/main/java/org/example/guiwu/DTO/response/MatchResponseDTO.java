package org.example.guiwu.DTO.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 匹配结果里展示的是“对方”的信息，以及本次匹配的得分明细。
 */
@Data
@Builder
public class MatchResponseDTO {

    private Long id;

    /** 对方物品 ID */
    private Long itemId;

    private String itemType;

    private String title;

    private String coverUrl;

    private String category;

    private String area;

    private String location;

    private LocalDateTime eventTime;

    private String publisherName;

    private BigDecimal score;

    private BigDecimal imageScore;

    private BigDecimal textScore;

    private String status;

    private LocalDateTime createdAt;
}
