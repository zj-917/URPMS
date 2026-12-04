package com.urpms;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 应用启动入口。
 *
 * @MapperScan 统一扫描 Mapper 包；启动完成后 ProjectCodeSeqInitializer 会对齐项目编号流水，
 * 因此首次运行前必须先执行 schema.sql 与 data.sql —— 应用不会自建表。
 */
@SpringBootApplication
@MapperScan("com.urpms.mapper")
public class UrpmsApplication {
    public static void main(String[] args) {
        SpringApplication.run(UrpmsApplication.class, args);
    }
}
