package org.example.guiwu.DTO.command;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AdminItemQuery extends ItemQuery {

    private String status;
}
