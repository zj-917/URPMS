package com.urpms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.urpms.entity.ApprovalRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 审批轨迹表（approval_record）的访问入口，只继承 BaseMapper。
 *
 * 调用方只有 ProjectService：每次状态迁移写入一行，详情页按时间正序读取。
 * 记录只增不改，项目被逻辑删除后仍保留，用于追溯。
 */
@Mapper
public interface ApprovalRecordMapper extends BaseMapper<ApprovalRecord> {
}
