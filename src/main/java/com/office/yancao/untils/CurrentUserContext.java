package com.office.yancao.untils;

/**
 * 当前请求的登录用户。由 JWT 拦截器写入，请求结束时清理。
 */
public final class CurrentUserContext {

    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();

    private CurrentUserContext() {
    }

    public static void setUserId(Long userId) {
        USER_ID.set(userId);
    }

    public static Long getUserId() {
        return USER_ID.get();
    }

    public static Long requireUserId() {
        Long userId = USER_ID.get();
        if (userId == null) {
            throw new IllegalStateException("当前请求未登录");
        }
        return userId;
    }

    public static void clear() {
        USER_ID.remove();
    }
}
