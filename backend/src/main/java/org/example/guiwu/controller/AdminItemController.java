package org.example.guiwu.controller;

import jakarta.annotation.Resource;
import org.example.guiwu.DTO.command.AdminItemQuery;
import org.example.guiwu.DTO.response.ItemResponseDTO;
import org.example.guiwu.common.PageResult;
import org.example.guiwu.common.Result;
import org.example.guiwu.service.LostItemService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/item")
public class AdminItemController {

    @Resource
    private LostItemService lostItemService;

    @GetMapping("/page")
    public Result<PageResult<ItemResponseDTO>> page(AdminItemQuery query) {
        return Result.ok(lostItemService.adminPage(query));
    }

    @PostMapping("/{id}/offline")
    public Result<Void> offline(@PathVariable Long id) {
        lostItemService.adminOffline(id);
        return Result.ok();
    }

    @PostMapping("/{id}/restore")
    public Result<Void> restore(@PathVariable Long id) {
        lostItemService.adminRestore(id);
        return Result.ok();
    }
}
