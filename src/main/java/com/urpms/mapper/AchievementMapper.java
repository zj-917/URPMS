package com.urpms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.urpms.entity.Achievement;
import org.apache.ibatis.annotations.Mapper;

/**
 * 成果表（achievement）的访问入口，只继承 BaseMapper。
 *
 * 调用方：AchievementService 增删改查与查重；ReportService、ProfileService 统计数量；
 * ProjectService 在删除项目时解除成果关联。
 */
@Mapper
public interface AchievementMapper extends BaseMapper<Achievement> {
}
