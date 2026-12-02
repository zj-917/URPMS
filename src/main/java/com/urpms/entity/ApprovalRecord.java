package com.urpms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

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
