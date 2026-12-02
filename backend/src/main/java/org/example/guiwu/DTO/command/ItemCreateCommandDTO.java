package org.example.guiwu.DTO.command;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ItemCreateCommandDTO {

    @NotBlank(message = "请选择信息类型")
    private String itemType;

    @NotBlank(message = "标题不能为空")
    @Size(min = 2, max = 100, message = "标题长度必须在 2 到 100 个字符之间")
    private String title;

    @Size(max = 1000, message = "描述不能超过 1000 个字符")
    private String description;

    @NotBlank(message = "请选择物品分类")
    private String category;

    @Size(max = 30, message = "区域不能超过 30 个字符")
    private String area;

    @Size(max = 200, message = "地点不能超过 200 个字符")
    private String location;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime eventTime;

    @NotBlank(message = "请填写联系方式")
    @Size(max = 100, message = "联系方式不能超过 100 个字符")
    private String contact;

    @Size(max = 255, message = "图片地址过长")
    private String coverUrl;
}
