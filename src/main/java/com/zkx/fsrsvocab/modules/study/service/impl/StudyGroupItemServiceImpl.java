package com.zkx.fsrsvocab.modules.study.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroupItem;
import com.zkx.fsrsvocab.modules.study.mapper.StudyGroupItemMapper;
import com.zkx.fsrsvocab.modules.study.service.StudyGroupItemService;
import org.springframework.stereotype.Service;

@Service
public class StudyGroupItemServiceImpl extends ServiceImpl<StudyGroupItemMapper, StudyGroupItem>
        implements StudyGroupItemService {
}
