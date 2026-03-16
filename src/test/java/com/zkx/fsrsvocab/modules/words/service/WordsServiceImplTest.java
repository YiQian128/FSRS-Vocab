package com.zkx.fsrsvocab.modules.words.service;

import com.zkx.fsrsvocab.modules.auth.entity.UserSettings;
import com.zkx.fsrsvocab.modules.auth.service.UserSettingsService;
import com.zkx.fsrsvocab.modules.wordbook.entity.Wordbook;
import com.zkx.fsrsvocab.modules.wordbook.mapper.WordbookMapper;
import com.zkx.fsrsvocab.modules.words.dto.DictWordListRow;
import com.zkx.fsrsvocab.modules.words.dto.WordSearchResp;
import com.zkx.fsrsvocab.modules.words.mapper.DictWordMapper;
import com.zkx.fsrsvocab.modules.words.service.impl.WordsServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WordsServiceImplTest {

    @Mock
    private DictWordMapper dictWordMapper;

    @Mock
    private WordbookMapper wordbookMapper;

    @Mock
    private UserSettingsService userSettingsService;

    @InjectMocks
    private WordsServiceImpl wordsService;

    private Wordbook wordbook;
    private DictWordListRow row;
    private UserSettings settings;

    @BeforeEach
    void setUp() {
        wordbook = new Wordbook();
        wordbook.setId(1L);
        when(wordbookMapper.selectById(1L)).thenReturn(wordbook);

        settings = new UserSettings();
        settings.setUserId(1L);
        settings.setCurrentWordbookId(1L);
        settings.setListPageSize(20);
        settings.setListDefaultView("ALL");
        settings.setTimezoneId("Asia/Shanghai");
        when(userSettingsService.getOrCreateEntity(1L)).thenReturn(settings);

        row = new DictWordListRow();
        row.setWordId(101L);
        row.setWordbookId(1L);
        row.setSeqNo(12);
        row.setWord("abandon");
        row.setCoreMeaning("放弃");
        row.setUserStatus("LEARNING");
    }

    @Test
    void searchWordsLearningDefaultsToSequenceSort() {
        when(dictWordMapper.countListRows(1L, 1L, "LEARNING")).thenReturn(1L);
        when(dictWordMapper.selectListRows(1L, 1L, "LEARNING", "SEQUENCE", 0, 20))
                .thenReturn(List.of(row));

        WordSearchResp response = wordsService.searchWords(1L, 1L, "LEARNING", null, 1, 20);

        assertNotNull(response);
        assertEquals("LEARNING", response.getView());
        assertEquals("SEQUENCE", response.getSort());
        assertEquals(1L, response.getTotalWords());
        assertEquals(1, response.getItems().size());
        verify(dictWordMapper).selectListRows(1L, 1L, "LEARNING", "SEQUENCE", 0, 20);
    }

    @Test
    void searchWordsUsesExplicitDueAtSort() {
        when(dictWordMapper.countListRows(1L, 1L, "LEARNING")).thenReturn(1L);
        when(dictWordMapper.selectListRows(1L, 1L, "LEARNING", "DUE_AT", 0, 20))
                .thenReturn(List.of(row));

        WordSearchResp response = wordsService.searchWords(1L, 1L, "LEARNING", "DUE_AT", 1, 20);

        assertNotNull(response);
        assertEquals("DUE_AT", response.getSort());
        verify(dictWordMapper).selectListRows(1L, 1L, "LEARNING", "DUE_AT", 0, 20);
    }

    @Test
    void searchWordsReviewKeepsReviewStatusRows() {
        row.setUserStatus("REVIEW");
        when(dictWordMapper.countListRows(1L, 1L, "REVIEW")).thenReturn(1L);
        when(dictWordMapper.selectListRows(1L, 1L, "REVIEW", "SEQUENCE", 0, 20))
                .thenReturn(List.of(row));

        WordSearchResp response = wordsService.searchWords(1L, 1L, "REVIEW", null, 1, 20);

        assertNotNull(response);
        assertEquals("REVIEW", response.getView());
        assertEquals("REVIEW", response.getItems().getFirst().getUserStatus());
        verify(dictWordMapper).selectListRows(1L, 1L, "REVIEW", "SEQUENCE", 0, 20);
    }
}
