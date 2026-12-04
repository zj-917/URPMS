package com.urpms.common;

/**
 * 业务异常：表示"可以告诉用户"的失败，不是程序缺陷。
 *
 * 默认 code 为 400；需要区分语义时可显式传入，例如越权用 403。
 * 全局异常处理器会把它翻译成 {code,msg}，不记录错误日志、不暴露堆栈。
 */
public class BizException extends RuntimeException {
    private final int code;

    public BizException(String message) {
        this(400, message);
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
