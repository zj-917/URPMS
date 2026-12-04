package com.urpms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 学院，对应 sys_dept。
 *
 * code 参与项目编号前缀（URP{年}-{学院码}-{4 位流水}），一旦被历史编号引用就不宜再改。
 * 删除前会检查是否仍有用户或项目引用。
 */
@Data
@TableName("sys_dept")
public class SysDept {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private String name;
    private String code;
}
