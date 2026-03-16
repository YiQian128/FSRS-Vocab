package com.zkx.fsrsvocab.modules.study.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zkx.fsrsvocab.modules.study.entity.ReviewLog;
import com.zkx.fsrsvocab.modules.study.mapper.ReviewLogMapper;
import com.zkx.fsrsvocab.modules.study.service.ReviewLogService;
import org.springframework.stereotype.Service;

@Service
public class ReviewLogServiceImpl extends ServiceImpl<ReviewLogMapper, ReviewLog> implements ReviewLogService {
}
