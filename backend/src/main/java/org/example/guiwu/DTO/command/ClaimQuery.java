package org.example.guiwu.DTO.command;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.example.guiwu.common.PageQuery;

@Data
@EqualsAndHashCode(callSuper = true)
public class ClaimQuery extends PageQuery {

    private String status;
}
