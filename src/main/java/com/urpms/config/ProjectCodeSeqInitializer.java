package com.urpms.config;

import com.urpms.mapper.ProjectMapper;
import com.urpms.mapper.SysSeqMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 启动时按项目表中已有的编号对齐 sys_seq 的起点。
 * 只在启动阶段执行一次（此时没有并发审批），运行时取号不读 project 表，
 * 否则 INSERT ... SELECT FROM project 会在事务内对 project 加共享锁，
 * 与审批更新 project 行形成锁顺序反转，并发时触发死锁。
 */
@Component
public class ProjectCodeSeqInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ProjectCodeSeqInitializer.class);

    private final ProjectMapper projectMapper;
    private final SysSeqMapper seqMapper;

    public ProjectCodeSeqInitializer(ProjectMapper projectMapper, SysSeqMapper seqMapper) {
        this.projectMapper = projectMapper;
        this.seqMapper = seqMapper;
    }

    @Override
/** 启动时执行：读取全部历史编号（含已逻辑删除），把流水抬到不低于最大值。 */
    public void run(ApplicationArguments args) {
        // 必须包含已逻辑删除的项目：它们的编号仍占用唯一索引，不能被重新分配
        List<String> codes = projectMapper.selectAllCodes();
        Map<String, Integer> max = new HashMap<>();
        for (String code : codes) {
            if (code == null) {
                continue;
            }
            int dash = code.lastIndexOf('-');
            if (dash <= 0 || dash == code.length() - 1) {
                continue;
            }
            try {
                int serial = Integer.parseInt(code.substring(dash + 1));
                max.merge(code.substring(0, dash + 1), serial, Math::max);
            } catch (NumberFormatException ignored) {
                // 非「前缀-流水」格式的历史编号跳过
            }
        }
        int seeded = 0;
        for (Map.Entry<String, Integer> e : max.entrySet()) {
            seeded += seqMapper.seedIfAbsent(e.getKey(), e.getValue());
            // 备份恢复等场景下流水可能落后于实际编号，抬到与历史一致
            seqMapper.raiseTo(e.getKey(), e.getValue());
        }
        if (seeded > 0) {
            log.info("编号流水已按历史数据对齐 {} 个前缀", seeded);
        }
    }
}
