package com.college.docverify.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class SecretCipherTest {

    private static final String KEY = "a-test-key-that-is-at-least-32-characters-long";

    @Test
    void decryptReturnsWhatWasEncrypted() {
        SecretCipher cipher = new SecretCipher(KEY);
        String encrypted = cipher.encrypt("GEZDGNBVGY3TQOJQ");
        assertThat(encrypted).doesNotContain("GEZDGNBV");
        assertThat(cipher.decrypt(encrypted)).isEqualTo("GEZDGNBVGY3TQOJQ");
    }

    @Test
    void sameValueEncryptsDifferentlyEachTime() {
        SecretCipher cipher = new SecretCipher(KEY);
        assertThat(cipher.encrypt("secret")).isNotEqualTo(cipher.encrypt("secret"));
    }

    @Test
    void wrongKeyOrTamperedDataIsRefused() {
        String encrypted = new SecretCipher(KEY).encrypt("secret");
        assertThatThrownBy(() -> new SecretCipher("another-key-that-is-also-32-characters-long!!").decrypt(encrypted))
                .isInstanceOf(IllegalStateException.class);
        char first = encrypted.charAt(20);
        String tampered = encrypted.substring(0, 20) + (first == 'A' ? 'B' : 'A') + encrypted.substring(21);
        assertThatThrownBy(() -> new SecretCipher(KEY).decrypt(tampered)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shortKeyFailsAtStartup() {
        assertThatThrownBy(() -> new SecretCipher("too-short")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new SecretCipher("")).isInstanceOf(IllegalStateException.class);
    }
}