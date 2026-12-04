package com.urpms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 项目参与关系，对应 project_member，只存「参与人」。
 *
 * 负责人不在本表，靠 project.leader_id 表达；因此行级可见性要同时看两处：
 * leader_id = 当前用户，或本表存在当前用户的记录。
 * 参与人必须是正常状态的学生，单一项目上限 20 人。
 */
@Data
@TableName("project_member")
public class ProjectMember {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer projectId;
    private Integer userId;
    private String memberRole;

    @TableField(exist = false)
    private String userName;
}
