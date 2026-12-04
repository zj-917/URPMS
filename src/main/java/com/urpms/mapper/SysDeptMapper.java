package com.urpms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.urpms.entity.SysDept;
import org.apache.ibatis.annotations.Mapper;

/**
 * 学院表（sys_dept）的访问入口，只继承 BaseMapper。
 *
 * 调用方：SystemService 维护学院，AuthInterceptor 回填会话中的学院名，
 * ProjectService 取编号前缀，ReportService 做学院分布统计，ProfileService 与 AuthController 拼展示数据。
 */
@Mapper
public interface SysDeptMapper extends BaseMapper<SysDept> {
}
