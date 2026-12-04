package com.urpms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.urpms.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户表（sys_user）的访问入口，只继承 BaseMapper。
 *
 * 被最多模块引用：AuthInterceptor 每请求回查状态与角色，AuthController 校验登录，
 * SystemService 维护用户，ProjectService、AchievementService、FundService 校验教师与成员身份，
 * ProfileService 读写本人资料。
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
