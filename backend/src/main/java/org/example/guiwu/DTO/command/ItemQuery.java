package org.example.guiwu.DTO.command;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.example.guiwu.common.PageQuery;

@Data
@EqualsAndHashCode(callSuper = true)
public class ItemQuery extends PageQuery {

    private String itemType;

    private String category;

    private String area;

    private String keyword;
}
