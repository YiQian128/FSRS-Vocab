package com.zkx.fsrsvocab.modules.study.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zkx.fsrsvocab.modules.study.entity.UserDailyStats;
import com.zkx.fsrsvocab.modules.study.mapper.UserDailyStatsMapper;
import com.zkx.fsrsvocab.modules.study.service.UserDailyStatsService;
import org.springframework.stereotype.Service;

@Service
public class UserDailyStatsServiceImpl extends ServiceImpl<UserDailyStatsMapper, UserDailyStats>
        implements UserDailyStatsService {
}
