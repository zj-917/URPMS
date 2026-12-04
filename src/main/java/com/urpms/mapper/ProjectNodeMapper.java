package com.urpms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.urpms.entity.ProjectNode;
import org.apache.ibatis.annotations.Mapper;

/**
 * 里程碑节点表（project_node）的访问入口，只继承 BaseMapper。
 *
 * 调用方只有 ProjectService：节点增删查、结题前的完成度校验、详情页整体进度计算。
 */
@Mapper
public interface ProjectNodeMapper extends BaseMapper<ProjectNode> {
}
