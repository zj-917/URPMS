package com.urpms.auth;

/** 当前登录用户上下文，由 AuthInterceptor 写入、请求结束时清理。 */
public final class UserContext {

    private static final ThreadLocal<SessionUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(SessionUser user) {
        HOLDER.set(user);
    }

    public static SessionUser get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
