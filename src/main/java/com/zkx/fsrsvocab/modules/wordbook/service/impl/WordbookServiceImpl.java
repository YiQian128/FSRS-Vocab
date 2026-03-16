package com.zkx.fsrsvocab.modules.wordbook.service.impl;

import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.constants.Defaults;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.dto.UpdateUserSettingsReq;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.auth.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.wordbook.dto.SwitchWordbookResp;
import com.zkx.fsrsvocab.modules.wordbook.dto.WordbookItemResp;
import com.zkx.fsrsvocab.modules.wordbook.dto.WordbookWithCountRow;
import com.zkx.fsrsvocab.modules.wordbook.entity.Wordbook;
import com.zkx.fsrsvocab.modules.wordbook.mapper.WordbookMapper;
import com.zkx.fsrsvocab.modules.wordbook.service.WordbookService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WordbookServiceImpl implements WordbookService {

    private final WordbookMapper wordbookMapper;
    private final UserSettingsService userSettingsService;

    @Override
    public List<WordbookItemResp> listWordbooks(Long userId) {
        if (userId == null) {
            throw BizException.of(ErrorCode.AUTH_UNAUTHORIZED);
        }

        UserSettings settings = userSettingsService.getOrCreateEntity(userId);
        Long currentWordbookId = settings.getCurrentWordbookId() != null
                ? settings.getCurrentWordbookId()
                : Defaults.DEFAULT_WORDBOOK_ID;

        List<WordbookWithCountRow> rows = wordbookMapper.selectWordbooksWithCount(userId);
        List<WordbookItemResp> result = new ArrayList<>(rows.size());
        for (WordbookWithCountRow row : rows) {
            boolean current = currentWordbookId.equals(row.getId());
            result.add(new WordbookItemResp(
                    row.getId(),
                    row.getCode(),
                    row.getName(),
                    row.getLevel(),
                    row.getDescription(),
                    row.getTotalWords() != null ? row.getTotalWords() : 0L,
                    current,
                    row.getReviewStageWords() != null ? row.getReviewStageWords() : 0L));
        }
        return result;
    }

    @Override
    @Transactional
    public SwitchWordbookResp switchWordbook(Long userId, Long wordbookId) {
        if (userId == null) {
            throw BizException.of(ErrorCode.AUTH_UNAUTHORIZED);
        }
        if (wordbookId == null || wordbookId <= 0) {
            throw BizException.of(ErrorCode.PARAM_ERROR);
        }

        Wordbook wordbook = wordbookMapper.selectById(wordbookId);
        if (wordbook == null) {
            throw BizException.of(ErrorCode.WORDBOOK_NOT_FOUND);
        }

        UserSettings settings = userSettingsService.getOrCreateEntity(userId);
        if (wordbookId.equals(settings.getCurrentWordbookId())) {
            return new SwitchWordbookResp(wordbookId, wordbook.getName());
        }

        UpdateUserSettingsReq req = new UpdateUserSettingsReq();
        req.setCurrentWordbookId(wordbookId);
        userSettingsService.update(userId, req);

        return new SwitchWordbookResp(wordbookId, wordbook.getName());
    }
}
