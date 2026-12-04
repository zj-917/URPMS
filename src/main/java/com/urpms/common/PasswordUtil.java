package com.urpms.common;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 口令摘要工具。演示项目采用 SHA-256(password + username) 加盐摘要，
 * 避免明文存储；生产环境应替换为 BCrypt / Argon2 等带工作因子的算法。
 */
public final class PasswordUtil {

    private PasswordUtil() {
    }

/** 生成摘要：盐取用户名，保证同一口令在不同账号下密文不同。 */
    public static String encode(String rawPassword, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest((rawPassword + salt).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

/** 校验口令：按同样规则重算摘要后比对。 */
    public static boolean matches(String rawPassword, String salt, String encoded) {
        return encode(rawPassword, salt).equalsIgnoreCase(encoded);
    }
}
