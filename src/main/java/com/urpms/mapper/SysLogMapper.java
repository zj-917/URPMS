package com.urpms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.urpms.entity.SysLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 操作日志表（sys_log）的访问入口，只继承 BaseMapper。
 *
 * 调用方只有 SystemService：写日志与最近日志查询。日志只用于追溯，不参与任何业务判断。
 */
@Mapper
public interface SysLogMapper extends BaseMapper<SysLog> {
}
