package com.urpms.auth;

/** 当前登录用户上下文，由 AuthInterceptor 写入、请求结束时清理。 */
public final class UserContext {

    private static final ThreadLocal<SessionUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

/** 绑定当前请求的用户，由拦截器在 preHandle 中调用。 */
    public static void set(SessionUser user) {
        HOLDER.set(user);
    }

/** 取当前请求的用户；未登录时为 null，调用方不应假定它非空。 */
    public static SessionUser get() {
        return HOLDER.get();
    }

/** 请求结束时清理。必须调用，否则线程复用会把上一个请求的用户带给下一个。 */
    public static void clear() {
        HOLDER.remove();
    }
}
