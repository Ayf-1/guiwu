package org.example.guiwu.DTO.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ClaimResponseDTO {

    private Long id;

    private Long itemId;

    private String itemTitle;

    private String itemType;

    private String itemCoverUrl;

    private Long matchId;

    private Long applicantId;

    private String applicantName;

    private Long ownerId;

    private String ownerName;

    private String message;

    private String status;

    /** APPLICANT / OWNER / ADMIN，前端据此决定展示哪些操作 */
    private String viewerRole;

    /** 仅发布者、管理员，或认领通过后的申请人可见 */
    private String contact;

    private LocalDateTime createdAt;

    private LocalDateTime handledAt;
}
