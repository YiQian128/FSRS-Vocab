package com.zkx.fsrsvocab.modules.words.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zkx.fsrsvocab.modules.words.entity.UserWordState;
import com.zkx.fsrsvocab.modules.words.mapper.UserWordStateMapper;
import com.zkx.fsrsvocab.modules.words.service.UserWordStateService;
import org.springframework.stereotype.Service;

@Service
public class UserWordStateServiceImpl extends ServiceImpl<UserWordStateMapper, UserWordState>
        implements UserWordStateService {
}
