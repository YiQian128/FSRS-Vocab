package com.zkx.fsrsvocab.modules.words.controller;

import com.zkx.fsrsvocab.common.api.ApiResponse;
import com.zkx.fsrsvocab.config.security.jwt.JwtUserPrincipal;
import com.zkx.fsrsvocab.modules.words.dto.WordDetailResp;
import com.zkx.fsrsvocab.modules.words.dto.WordGroupResp;
import com.zkx.fsrsvocab.modules.words.dto.WordSearchResp;
import com.zkx.fsrsvocab.modules.words.service.WordsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "words-controller", description = "单词查询")
@RestController
@RequestMapping("/api/words")
@RequiredArgsConstructor
public class WordsController {

    private final WordsService wordsService;

    @Operation(summary = "按分组获取单词", description = "按当前词书和分组序号读取登录用户的单词分组。")
    @GetMapping("/group")
    public ApiResponse<WordGroupResp> getWordsByGroup(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @RequestParam(required = false) Long wordbookId,
            @RequestParam Integer listNo) {
        return ApiResponse.ok(wordsService.getWordsByGroup(principal.getUserId(), wordbookId, listNo));
    }

    @Operation(summary = "搜索单词", description = "按视图、排序和分页参数检索当前登录用户的单词列表。")
    @GetMapping("/search")
    public ApiResponse<WordSearchResp> searchWords(
            @AuthenticationPrincipal JwtUserPrincipal principal,
            @RequestParam(required = false) Long wordbookId,
            @RequestParam(required = false) String view,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer pageSize) {
        return ApiResponse.ok(wordsService.searchWords(principal.getUserId(), wordbookId, view, sort, page, pageSize));
    }

    @Operation(summary = "单词详情", description = "获取指定单词的静态词条详情。")
    @GetMapping("/{wordId}")
    public ApiResponse<WordDetailResp> detail(@PathVariable Long wordId) {
        return ApiResponse.ok(wordsService.getWordDetail(wordId));
    }
}
