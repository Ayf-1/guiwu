package org.example.guiwu.DTO.command;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ClaimCreateCommandDTO {

    @NotNull(message = "请选择要认领的物品")
    private Long itemId;

    /** 从匹配结果发起认领时带上，便于完成后同步结束双方物品 */
    private Long matchId;

    @Size(max = 500, message = "认领说明不能超过 500 个字符")
    private String message;
}
