package com.urpms.controller;

import com.urpms.auth.UserContext;
import com.urpms.common.Result;
import com.urpms.service.ReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 统计报表入口：工作台指标与图表数据。
 *
 * 两个接口都是只读聚合，返回结构与前端 KPI 卡片、ECharts 配置一一对应。
 */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/overview")
/** 工作台指标：项目数、执行中、待办、已支出、待审支出、成果数。 */
    public Result<Map<String, Object>> overview() {
        return Result.ok(reportService.overview(UserContext.get()));
    }

    @GetMapping("/charts")
/** 图表数据：四类分布、经费科目结构、近 12 月趋势与执行明细。 */
    public Result<Map<String, Object>> charts() {
        return Result.ok(reportService.charts(UserContext.get()));
    }
}
