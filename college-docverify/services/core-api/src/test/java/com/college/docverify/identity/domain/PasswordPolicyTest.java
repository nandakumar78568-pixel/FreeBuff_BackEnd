package com.college.docverify.identity.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.college.docverify.common.error.DocVerifyException;
import org.junit.jupiter.api.Test;

class PasswordPolicyTest {

    @Test
    void goodPasswordIsAccepted() {
        assertThatCode(() -> PasswordPolicy.check("correct-horse-battery-9")).doesNotThrowAnyException();
    }

    @Test
    void shortOnlyLettersOnlyDigitsAndTooLongAreRejected() {
        for (String bad : new String[] {null, "short1", "onlylettersonlyletters", "123456789012345", "a1".repeat(40)}) {
            assertThatThrownBy(() -> PasswordPolicy.check(bad)).isInstanceOf(DocVerifyException.class);
        }
    }
}