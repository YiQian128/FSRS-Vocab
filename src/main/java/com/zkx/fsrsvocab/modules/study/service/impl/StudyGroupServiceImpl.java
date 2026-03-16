package com.zkx.fsrsvocab.modules.study.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import com.zkx.fsrsvocab.modules.study.mapper.StudyGroupMapper;
import com.zkx.fsrsvocab.modules.study.service.StudyGroupService;
import org.springframework.stereotype.Service;

@Service
public class StudyGroupServiceImpl extends ServiceImpl<StudyGroupMapper, StudyGroup> implements StudyGroupService {
}
