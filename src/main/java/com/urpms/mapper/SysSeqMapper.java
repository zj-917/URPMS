package com.urpms.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 编号流水。
 * 运行时只访问 sys_seq 一张表：INSERT ... ON DUPLICATE KEY UPDATE 会持有该前缀的行锁
 * 直到事务提交，并发审批在此排队，保证不会分配出相同流水。
 * 不在事务内读 project 表，避免与"审批时更新 project 行"形成锁顺序反转导致死锁。
 */
@Mapper
public interface SysSeqMapper {

    /** 原子自增；首次使用时插入初值 1。返回影响行数（1=新增，2=更新）。 */
    @Insert("INSERT INTO sys_seq(prefix, val) VALUES(#{prefix}, 1) "
            + "ON DUPLICATE KEY UPDATE val = val + 1")
    int increase(@Param("prefix") String prefix);

    /** 读回本次分配到的流水（同一事务可见自己的更新）。 */
    @Select("SELECT val FROM sys_seq WHERE prefix = #{prefix}")
    Integer current(@Param("prefix") String prefix);

    /** 仅当该前缀尚无记录时写入起点，供启动时按历史编号对齐。 */
    @Insert("INSERT INTO sys_seq(prefix, val) "
            + "SELECT #{prefix}, #{val} FROM DUAL "
            + "WHERE NOT EXISTS (SELECT 1 FROM sys_seq WHERE prefix = #{prefix})")
    int seedIfAbsent(@Param("prefix") String prefix, @Param("val") int val);

    /**
     * 将流水抬到不低于给定值。
     * 用于数据库从备份恢复、流水表落后于实际编号的场景：只补空值不足以避免撞号。
     */
    @Update("UPDATE sys_seq SET val = #{val} WHERE prefix = #{prefix} AND val < #{val}")
    int raiseTo(@Param("prefix") String prefix, @Param("val") int val);
}
