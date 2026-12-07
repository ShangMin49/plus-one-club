package com.plusoneclub.util;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * 產生 6 碼大寫英數驗證碼（供 hostCode 與 cancelCode 使用）。
 */
@Component
public class CodeGenerator {

    private static final String CHARSET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int CODE_LENGTH = 6;

    private final SecureRandom secureRandom = new SecureRandom();

    public String generate() {
        StringBuilder builder = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            int index = secureRandom.nextInt(CHARSET.length());
            builder.append(CHARSET.charAt(index));
        }
        return builder.toString();
    }
}
