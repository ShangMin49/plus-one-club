package com.plusoneclub.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CodeGenerator 單元測試。
 */
class CodeGeneratorTest {

    private final CodeGenerator codeGenerator = new CodeGenerator();

    @Test
    void generate_returnsSixCharacterUppercaseAlphanumericCode() {
        for (int i = 0; i < 20; i++) {
            String code = codeGenerator.generate();
            assertThat(code).matches("^[A-Z0-9]{6}$");
        }
    }
}
