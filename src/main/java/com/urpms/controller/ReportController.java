package com.urpms.controller;

import com.urpms.auth.UserContext;
import com.urpms.common.Result;
import com.urpms.service.ReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.ok(reportService.overview(UserContext.get()));
    }

    @GetMapping("/charts")
    public Result<Map<String, Object>> charts() {
        return Result.ok(reportService.charts(UserContext.get()));
    }
}
