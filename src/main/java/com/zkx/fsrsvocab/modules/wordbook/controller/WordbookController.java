package com.zkx.fsrsvocab.modules.wordbook.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import com.zkx.fsrsvocab.modules.wordbook.dto.WordbookItemResp;
import com.zkx.fsrsvocab.modules.wordbook.service.WordbookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "wordbook-controller", description = "词书管理")
@RestController
@RequestMapping("/api/wordbook")
@RequiredArgsConstructor
public class WordbookController {

    private final WordbookService wordbookService;

    @Operation(summary = "获取词书列表", description = "返回当前登录用户可见的词书列表，并标记当前选中的词书。")
    @GetMapping("/list")
    public ApiResponse<List<WordbookItemResp>> list(@AuthenticationPrincipal JwtUserPrincipal principal) {
        return ApiResponse.ok(wordbookService.listWordbooks(principal.getUserId()));
    }
}
