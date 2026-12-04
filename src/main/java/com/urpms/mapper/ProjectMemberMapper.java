package com.urpms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.urpms.entity.ProjectMember;
import org.apache.ibatis.annotations.Mapper;

/**
 * 项目成员表（project_member）的访问入口，只继承 BaseMapper。
 *
 * 调用方：ProjectService 维护参与人、拼行级可见性；ProfileService 统计「我参与的项目」。
 * 表内只存参与人，负责人由 project.leader_id 表达。
 */
@Mapper
public interface ProjectMemberMapper extends BaseMapper<ProjectMember> {
}
