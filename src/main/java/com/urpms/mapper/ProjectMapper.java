package com.urpms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.urpms.entity.Project;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 项目表（project）的访问入口，大部分查询继承自 BaseMapper。
 *
 * 被 6 个 Service 与启动时的编号对齐器共用；额外提供 selectAllCodes，
 * 用自定义 SQL 绕过逻辑删除，读取含已删除项目的编号。
 */
@Mapper
public interface ProjectMapper extends BaseMapper<Project> {

    /**
     * 读取全部项目编号，含已逻辑删除的记录。
     * 编号流水在启动时按此对齐：已删除项目的编号仍占用唯一索引，不能被重新分配。
     * 自定义 SQL 不经过逻辑删除注入，故能读到 deleted=1 的行。
     */
    @Select("SELECT code FROM project WHERE code IS NOT NULL")
    List<String> selectAllCodes();
}
