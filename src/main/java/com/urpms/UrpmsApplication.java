package com.urpms;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.urpms.mapper")
public class UrpmsApplication {
    public static void main(String[] args) {
        SpringApplication.run(UrpmsApplication.class, args);
    }
}
