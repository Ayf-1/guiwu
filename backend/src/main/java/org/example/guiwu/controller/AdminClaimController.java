package org.example.guiwu.controller;

import jakarta.annotation.Resource;
import org.example.guiwu.DTO.command.ClaimQuery;
import org.example.guiwu.DTO.response.ClaimResponseDTO;
import org.example.guiwu.common.PageResult;
import org.example.guiwu.common.Result;
import org.example.guiwu.service.ClaimService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/claim")
public class AdminClaimController {

    @Resource
    private ClaimService claimService;

    @GetMapping("/page")
    public Result<PageResult<ClaimResponseDTO>> page(ClaimQuery query) {
        return Result.ok(claimService.adminPage(query));
    }
}
