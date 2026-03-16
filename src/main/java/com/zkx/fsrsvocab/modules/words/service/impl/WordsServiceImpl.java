package com.zkx.fsrsvocab.modules.words.service.impl;

import com.zkx.fsrsvocab.common.api.ErrorCode;
import com.zkx.fsrsvocab.common.constants.Defaults;
import com.zkx.fsrsvocab.common.exception.BizException;
import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.auth.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.wordbook.entity.Wordbook;
import com.zkx.fsrsvocab.modules.wordbook.mapper.WordbookMapper;
import com.zkx.fsrsvocab.modules.words.dto.DictWordListRow;
import com.zkx.fsrsvocab.modules.words.dto.WordDetailResp;
import com.zkx.fsrsvocab.modules.words.dto.WordListItemResp;
import com.zkx.fsrsvocab.modules.words.dto.WordListSort;
import com.zkx.fsrsvocab.modules.words.dto.WordListView;
import com.zkx.fsrsvocab.modules.words.entity.DictWord;
import com.zkx.fsrsvocab.modules.words.mapper.DictWordMapper;
import com.zkx.fsrsvocab.modules.words.service.WordsService;
import com.zkx.fsrsvocab.modules.study.util.StudyTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WordsServiceImpl implements WordsService {

    private final DictWordMapper dictWordMapper;
    private final WordbookMapper wordbookMapper;
    private final UserSettingsService userSettingsService;

    @Override
    public com.zkx.fsrsvocab.modules.words.dto.WordGroupResp getWordsByGroup(Long userId, Long wordbookId,
            Integer listNo) {
        if (listNo == null || listNo < 1) {
            throw BizException.of(ErrorCode.PARAM_ERROR);
        }
        UserSettings settings = requireSettings(userId);
        ZoneId userZone = resolveUserZone(settings);
        Long resolvedWordbookId = resolveWordbookId(wordbookId, settings);

        return getWordsByGroupInternal(userId, resolvedWordbookId, listNo, settings, userZone);
    }

    @Override
    public com.zkx.fsrsvocab.modules.words.dto.WordSearchResp searchWords(Long userId, Long wordbookId, String view,
            String sort, Integer page, Integer pageSize) {
        UserSettings settings = requireSettings(userId);
        ZoneId userZone = resolveUserZone(settings);
        Long resolvedWordbookId = resolveWordbookId(wordbookId, settings);

        return searchWordsInternal(userId, resolvedWordbookId, view, sort, page, pageSize, settings, userZone);
    }

    private UserSettings requireSettings(Long userId) {
        if (userId == null) {
            throw BizException.of(ErrorCode.AUTH_UNAUTHORIZED);
        }
        return userSettingsService.getOrCreateEntity(userId);
    }

    private ZoneId resolveUserZone(UserSettings settings) {
        return StudyTime.parseUserZoneOrDefault(settings.getTimezoneId());
    }

    private Long resolveWordbookId(Long wordbookId, UserSettings settings) {
        Long resolved = wordbookId != null ? wordbookId : settings.getCurrentWordbookId();
        if (resolved == null || resolved <= 0) {
            throw BizException.of(ErrorCode.WORDBOOK_NOT_FOUND);
        }

        Wordbook wordbook = wordbookMapper.selectById(resolved);
        if (wordbook == null) {
            throw BizException.of(wordbookId != null ? ErrorCode.WORDBOOK_ID_INVALID : ErrorCode.WORDBOOK_NOT_FOUND);
        }
        return resolved;
    }

    private com.zkx.fsrsvocab.modules.words.dto.WordGroupResp getWordsByGroupInternal(
            Long userId, Long resolvedWordbookId, Integer listNo,
            UserSettings settings, ZoneId userZone) {

        int groupSize = settings.getGroupSize() != null ? settings.getGroupSize() : Defaults.DEFAULT_GROUP_SIZE;
        if (groupSize < 1) {
            groupSize = Defaults.DEFAULT_GROUP_SIZE;
        }

        String effectiveView = settings.getListDefaultView() != null ? settings.getListDefaultView() : "ALL";
        WordListView view = WordListView.fromNullable(effectiveView);

        long totalWords = dictWordMapper.countListRows(userId, resolvedWordbookId, view.name());
        long totalLists = ceilDiv(totalWords, groupSize);

        int offset = (listNo - 1) * groupSize;
        List<DictWordListRow> rows = dictWordMapper.selectListRows(userId, resolvedWordbookId, view.name(), null,
                offset, groupSize);
        List<WordListItemResp> items = toListItems(rows, userZone);

        com.zkx.fsrsvocab.modules.words.dto.WordGroupResp resp = new com.zkx.fsrsvocab.modules.words.dto.WordGroupResp();
        resp.setWordbookId(resolvedWordbookId);
        resp.setGroupSize(groupSize);
        resp.setTotalLists((int) totalLists);
        resp.setTotalWords(totalWords);
        resp.setCurrentListNo(listNo);
        resp.setItems(items);
        return resp;
    }

    private com.zkx.fsrsvocab.modules.words.dto.WordSearchResp searchWordsInternal(
            Long userId, Long resolvedWordbookId, String view, String sort,
            Integer page, Integer pageSize,
            UserSettings settings, ZoneId userZone) {

        int currentPage = page != null ? page : 1;
        if (currentPage < 1) {
            throw BizException.of(ErrorCode.PARAM_ERROR);
        }

        int effectivePageSize;
        if (pageSize != null) {
            effectivePageSize = pageSize;
        } else {
            effectivePageSize = settings.getListPageSize() != null
                    ? settings.getListPageSize()
                    : Defaults.DEFAULT_LIST_PAGE_SIZE;
        }
        if (effectivePageSize < Defaults.MIN_LIST_PAGE_SIZE || effectivePageSize > Defaults.MAX_LIST_PAGE_SIZE) {
            throw BizException.of(ErrorCode.PARAM_ERROR);
        }

        String effectiveView = view;
        if (effectiveView == null || effectiveView.isBlank()) {
            effectiveView = settings.getListDefaultView();
        }
        WordListView wordListView = WordListView.fromNullable(effectiveView);
        WordListSort wordListSort = WordListSort.fromNullable(sort);

        long totalWords = dictWordMapper.countListRows(userId, resolvedWordbookId, wordListView.name());
        long totalPages = ceilDiv(totalWords, effectivePageSize);

        int offset = (currentPage - 1) * effectivePageSize;
        List<DictWordListRow> rows = dictWordMapper.selectListRows(userId, resolvedWordbookId, wordListView.name(),
                wordListSort.name(), offset, effectivePageSize);
        List<WordListItemResp> items = toListItems(rows, userZone);

        com.zkx.fsrsvocab.modules.words.dto.WordSearchResp resp = new com.zkx.fsrsvocab.modules.words.dto.WordSearchResp();
        resp.setWordbookId(resolvedWordbookId);
        resp.setView(wordListView.name());
        resp.setSort(wordListSort.name());
        resp.setPage(currentPage);
        resp.setPageSize(effectivePageSize);
        resp.setTotalPages(totalPages);
        resp.setTotalWords(totalWords);
        resp.setItems(items);
        return resp;
    }

    @Override
    public WordDetailResp getWordDetail(Long wordId) {
        if (wordId == null || wordId <= 0) {
            throw BizException.of(ErrorCode.PARAM_ERROR);
        }

        DictWord word = dictWordMapper.selectById(wordId);
        if (word == null) {
            throw BizException.of(ErrorCode.WORD_NOT_FOUND);
        }

        return new WordDetailResp(
                word.getWordId(),
                word.getWordbookId(),
                word.getSeqNo(),
                word.getWord(),
                word.getLevel(),
                word.getPhoneticUk(),
                word.getPhoneticUs(),
                word.getAudioUk(),
                word.getAudioUs(),
                word.getCoreMeaning(),
                word.getExamMeaning(),
                word.getFullMeaning(),
                word.getMorpheme(),
                word.getEtymologyStory(),
                word.getExamFrequency(),
                word.getExamExamples(),
                word.getExtraExamples(),
                word.getInflections(),
                word.getDerivSynAnt(),
                word.getCollocations(),
                word.getExamContextData(),
                word.getExamInflectionData(),
                word.getExamCollocationData());
    }

    private List<WordListItemResp> toListItems(List<DictWordListRow> rows, ZoneId userZone) {
        List<WordListItemResp> items = new ArrayList<>(rows.size());
        int idx = 1;
        for (DictWordListRow row : rows) {
            items.add(new WordListItemResp(
                    row.getWordId(),
                    row.getSeqNo(),
                    idx++,
                    row.getWord(),
                    row.getCoreMeaning(),
                    row.getPhoneticUk(),
                    row.getPhoneticUs(),
                    row.getAudioUk(),
                    row.getAudioUs(),
                    row.getUserStatus(),
                    StudyTime.instantFromUtcLdt(row.getDueAt())));
        }
        return items;
    }

    private long ceilDiv(long a, long b) {
        if (b <= 0) {
            return 0;
        }
        return (a + b - 1) / b;
    }
}
