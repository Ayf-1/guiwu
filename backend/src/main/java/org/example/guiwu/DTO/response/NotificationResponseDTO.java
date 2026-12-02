package org.example.guiwu.DTO.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class NotificationResponseDTO {

    private Long id;

    private String bizType;

    private String title;

    private String content;

    private Long relatedId;

    private Integer isRead;

    private LocalDateTime createdAt;
}
