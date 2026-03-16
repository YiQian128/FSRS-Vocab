package com.zkx.fsrsvocab.modules.wordbook.service;

import com.zkx.fsrsvocab.modules.wordbook.dto.SwitchWordbookResp;
import com.zkx.fsrsvocab.modules.wordbook.dto.WordbookItemResp;

import java.util.List;
/**
 * WordbookService：应用基础组件。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/wordbook/service/WordbookService.java`
 */


public interface WordbookService {


    List<WordbookItemResp> listWordbooks(Long userId);


    SwitchWordbookResp switchWordbook(Long userId, Long wordbookId);
}
