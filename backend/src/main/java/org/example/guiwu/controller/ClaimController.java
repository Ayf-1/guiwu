package org.example.guiwu.controller;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.example.guiwu.DTO.command.ClaimCreateCommandDTO;
import org.example.guiwu.DTO.response.ClaimResponseDTO;
import org.example.guiwu.common.PageQuery;
import org.example.guiwu.common.PageResult;
import org.example.guiwu.common.Result;
import org.example.guiwu.service.ClaimService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/claim")
public class ClaimController {

    @Resource
    private ClaimService claimService;

    @PostMapping
    public Result<ClaimResponseDTO> create(@Valid @RequestBody ClaimCreateCommandDTO dto) {
        return Result.ok(claimService.create(dto));
    }

    @GetMapping("/my")
    public Result<PageResult<ClaimResponseDTO>> myPage(PageQuery query) {
        return Result.ok(claimService.myPage(query));
    }

    @GetMapping("/received")
    public Result<PageResult<ClaimResponseDTO>> receivedPage(PageQuery query) {
        return Result.ok(claimService.receivedPage(query));
    }

    @GetMapping("/my/item/{itemId}")
    public Result<ClaimResponseDTO> myClaimForItem(@PathVariable Long itemId) {
        return Result.ok(claimService.getMyClaimForItem(itemId));
    }

    @PostMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id) {
        claimService.approve(id);
        return Result.ok();
    }

    @PostMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id) {
        claimService.reject(id);
        return Result.ok();
    }

    @PostMapping("/{id}/complete")
    public Result<Void> complete(@PathVariable Long id) {
        claimService.complete(id);
        return Result.ok();
    }
}
