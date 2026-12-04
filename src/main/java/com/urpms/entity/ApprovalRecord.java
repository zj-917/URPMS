package com.urpms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 审批轨迹，对应 approval_record，只增不改。
 *
 * 每次状态迁移写一行：node 是环节名（提交申报 / 指导教师审核 / 科研处终审 / 结题确认 / 项目终止等），
 * result 取值 PASS、REJECT、SUBMIT、CANCEL、TERMINATE。详情页按时间正序展示，构成完整责任链。
 */
@Data
@TableName("approval_record")
public class ApprovalRecord {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer projectId;
    private String node;
    private Integer approverId;
    private String approverName;
    private String result;
    private String opinion;
    private LocalDateTime createTime;
}
