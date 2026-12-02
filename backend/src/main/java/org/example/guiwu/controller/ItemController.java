package org.example.guiwu.controller;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.example.guiwu.DTO.command.ItemCreateCommandDTO;
import org.example.guiwu.DTO.command.ItemQuery;
import org.example.guiwu.DTO.response.ItemResponseDTO;
import org.example.guiwu.DTO.response.MatchResponseDTO;
import org.example.guiwu.common.PageQuery;
import org.example.guiwu.common.PageResult;
import org.example.guiwu.common.Result;
import org.example.guiwu.service.LostItemService;
import org.example.guiwu.service.MatchService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/item")
public class ItemController {

    @Resource
    private LostItemService lostItemService;

    @Resource
    private MatchService matchService;

    @PostMapping
    public Result<ItemResponseDTO> create(@Valid @RequestBody ItemCreateCommandDTO dto) {
        return Result.ok(lostItemService.create(dto));
    }

    /**
     * 游客可访问：失物 / 招领分页列表
     */
    @GetMapping("/page")
    public Result<PageResult<ItemResponseDTO>> page(ItemQuery query) {
        return Result.ok(lostItemService.page(query));
    }

    /**
     * 游客可访问：物品详情。登录用户是自己的信息时，会额外返回联系方式。
     */
    @GetMapping("/detail/{id}")
    public Result<ItemResponseDTO> detail(@PathVariable Long id) {
        return Result.ok(lostItemService.detail(id));
    }

    @GetMapping("/my")
    public Result<PageResult<ItemResponseDTO>> myPage(PageQuery query) {
        return Result.ok(lostItemService.myPage(query));
    }

    /**
     * 匹配结果仅发布者或管理员可见
     */
    @GetMapping("/{id}/matches")
    public Result<List<MatchResponseDTO>> matches(@PathVariable Long id) {
        return Result.ok(matchService.listForItem(id));
    }

    @PutMapping("/{id}")
    public Result<ItemResponseDTO> update(@PathVariable Long id,
                                          @Valid @RequestBody ItemCreateCommandDTO dto) {
        return Result.ok(lostItemService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public Result<Void> offline(@PathVariable Long id) {
        lostItemService.offline(id);
        return Result.ok();
    }
}
