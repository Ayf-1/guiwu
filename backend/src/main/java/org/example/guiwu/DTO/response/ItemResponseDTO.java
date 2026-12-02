package org.example.guiwu.DTO.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ItemResponseDTO {

    private Long id;

    private Long publisherId;

    private String publisherName;

    private String itemType;

    private String title;

    private String description;

    private String category;

    private String area;

    private String location;

    private LocalDateTime eventTime;

    /** 仅发布者、管理员可见；认领通过后对认领人开放 */
    private String contact;

    private String coverUrl;

    private String status;

    private Integer matchCount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
