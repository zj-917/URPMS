package com.urpms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.urpms.entity.SysNotice;
import org.apache.ibatis.annotations.Mapper;

/**
 * 通知公告表（sys_notice）的访问入口，只继承 BaseMapper。
 *
 * 调用方只有 SystemService：列表按发布时间倒序，发布与删除都要求管理员权限。
 */
@Mapper
public interface SysNoticeMapper extends BaseMapper<SysNotice> {
}
