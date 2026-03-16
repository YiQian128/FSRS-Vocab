package com.zkx.fsrsvocab.modules.study.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.zkx.fsrsvocab.modules.study.entity.StudyGroup;
import com.zkx.fsrsvocab.modules.study.enums.StudyGroupStatus;
import com.zkx.fsrsvocab.modules.study.mapper.StudyGroupMapper;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
/**
 * StudyGroupGuard：study 模块的业务服务。
 * <p>
 * 负责封装业务规则、事务一致性、与 Mapper 交互，以及跨模块约束（如学习批次锁）。
 * <p>源码位置：`src/main/java/com/zkx/fsrsvocab/modules/study/service/StudyGroupGuard.java`
 */


@Component
public class StudyGroupGuard {

    private final StudyGroupMapper studyGroupMapper;

    public StudyGroupGuard(StudyGroupMapper studyGroupMapper) {
        this.studyGroupMapper = studyGroupMapper;
    }

    public boolean hasInProgressGroup(Long userId) {
        if (userId == null) {
            return false;
        }
        Long cnt = studyGroupMapper.selectCount(new LambdaQueryWrapper<StudyGroup>()
                .eq(StudyGroup::getUserId, userId)
                .eq(StudyGroup::getStatus, StudyGroupStatus.IN_PROGRESS.name()));
        return cnt != null && cnt > 0;
    }

    public int abortInProgressGroups(Long userId, LocalDateTime finishedAt) {
        if (userId == null || finishedAt == null) {
            return 0;
        }
        StudyGroup update = new StudyGroup();
        update.setStatus(StudyGroupStatus.ABORTED.name());
        update.setFinishedAt(finishedAt);
        update.setUpdatedAt(finishedAt);
        return studyGroupMapper.update(update, new LambdaUpdateWrapper<StudyGroup>()
                .eq(StudyGroup::getUserId, userId)
                .eq(StudyGroup::getStatus, StudyGroupStatus.IN_PROGRESS.name()));
    }
}
