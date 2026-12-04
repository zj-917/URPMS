package com.urpms.common;

/**
 * 统一响应体：code = 0 表示成功，非 0 为错误码。
 *
 * 约定：400 是业务或参数错误（BizException、参数校验、数据完整性冲突都归到这里），
 * 401 是未登录（由拦截器直接写出，不走 Controller）。
 * 前端 api.js 依此分流——401 跳登录，其余弹提示。新增错误码时要同步前端的判断分支。
 */
public class Result<T> {
    private int code;
    private String msg;
    private T data;

    public Result() {
    }

    public Result(int code, String msg, T data) {
        this.code = code;
        this.msg = msg;
        this.data = data;
    }

    public static <T> Result<T> ok(T data) {
        return new Result<>(0, "success", data);
    }

    public static <T> Result<T> ok() {
        return new Result<>(0, "success", null);
    }

    public static <T> Result<T> fail(String msg) {
        return new Result<>(400, msg, null);
    }

    public static <T> Result<T> fail(int code, String msg) {
        return new Result<>(code, msg, null);
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
