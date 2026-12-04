package com.urpms.common;

import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常出口：把各类异常统一翻译成 {code,msg}，让前端只处理一种响应结构。
 *
 * 分流原则：
 * 1. 业务异常按自带 code 原样返回，文案直接展示给用户；
 * 2. 参数类异常（校验失败、JSON 解析失败、类型不匹配）统一 400 并给出可读提示；
 * 3. 数据完整性冲突多为唯一索引或外键约束，也归为 400，避免把 SQL 细节透出去；
 * 4. 其余未预期异常记 error 日志后返回 500，前端只看到通用提示。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BizException.class)
/** 业务异常：按自带 code 返回，文案直接给用户，不记错误日志。 */
    public Result<Void> handleBiz(BizException e) {
        return Result.fail(e.getCode(), e.getMessage());
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
/** 表单参数校验失败：把字段错误整理成一句可读提示返回 400。 */
    public Result<Void> handleValidation(BindException e) {
        FieldError fe = e.getBindingResult().getFieldError();
        String msg = fe == null ? "参数校验不通过" : fe.getDefaultMessage();
        return Result.fail(msg);
    }

    @ExceptionHandler(ConstraintViolationException.class)
/** 路径或查询参数上的约束校验失败，同样归为 400。 */
    public Result<Void> handleConstraint(ConstraintViolationException e) {
        String msg = e.getConstraintViolations().stream()
                .findFirst().map(v -> v.getMessage()).orElse("参数校验不通过");
        return Result.fail(msg);
    }

    /**
     * 字段超长、唯一约束冲突等数据库约束异常，统一转成可读的 400，
     * 不把 DataIntegrityViolationException 这类技术异常暴露给用户。
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public Result<Void> handleDataIntegrity(DataIntegrityViolationException e) {
        log.warn("数据约束校验失败：{}", e.getMostSpecificCause().getMessage());
        return Result.fail(400, "提交的数据不符合约束：可能存在重复记录，或字段内容过长，请检查后重试");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
/** 请求体无法解析（JSON 语法错误、日期格式不对），提示检查参数格式。 */
    public Result<Void> handleUnreadable(HttpMessageNotReadableException e) {
        return Result.fail(400, "请求参数格式不正确，请检查日期、金额等字段");
    }

    /**
     * 方法不匹配（如 GET 一个只有 POST 的接口）属于客户端错误，
     * 不能落到兜底的 Exception 分支被当成 500，否则排查时会被误导。
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Result<Void> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        return Result.fail(405, "接口不支持 " + e.getMethod() + " 请求，请检查请求方法");
    }

    /** 路径/查询参数类型不合法（如 id 传了非数字）属客户端错误，返回 400。 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Result<Void> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return Result.fail(400, "参数 " + e.getName() + " 格式不正确");
    }

    /**
     * 静态资源缺失（含访问已废弃的 /h2-console）属正常 404，
     * 不应按 500 处理，也不应打 ERROR 日志污染运维输出。
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public Result<Void> handleNoResource(NoResourceFoundException e) {
        return Result.fail(404, "请求的资源不存在：" + e.getResourcePath());
    }

    @ExceptionHandler(Exception.class)
/** 兜底：未预期异常记 error 日志，对外只给通用提示，不暴露堆栈与 SQL。 */
    public Result<Void> handleOther(Exception e) {
        log.error("未处理异常", e);
        return Result.fail(500, "服务器内部错误，请稍后重试");
    }
}
