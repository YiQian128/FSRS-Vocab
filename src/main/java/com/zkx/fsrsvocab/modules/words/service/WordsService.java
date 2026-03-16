package com.zkx.fsrsvocab.modules.words.service;

import com.zkx.fsrsvocab.modules.words.dto.WordDetailResp;
import com.zkx.fsrsvocab.modules.words.dto.WordGroupResp;
import com.zkx.fsrsvocab.modules.words.dto.WordSearchResp;

/**
 * WordsService：应用基础组件。
 * <p>
 * 源码位置：`src/main/java/com/zkx/fsrsvocab/modules/words/service/WordsService.java`
 */

public interface WordsService {

    WordGroupResp getWordsByGroup(Long userId, Long wordbookId, Integer listNo);

    WordSearchResp searchWords(Long userId, Long wordbookId, String view, String sort, Integer page, Integer pageSize);

    WordDetailResp getWordDetail(Long wordId);
}
