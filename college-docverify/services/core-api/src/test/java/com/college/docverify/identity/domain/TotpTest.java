package com.college.docverify.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class TotpTest {

    /** The RFC 6238 test secret "12345678901234567890" in Base32. */
    private static final String RFC_SECRET = Base32.encode("12345678901234567890".getBytes(StandardCharsets.US_ASCII));

    @Test
    void base32RoundTrips() {
        byte[] data = {0, 1, 2, 3, (byte) 250, (byte) 255, 42, 7, 8, 9};
        assertThat(Base32.decode(Base32.encode(data))).isEqualTo(data);
        assertThat(RFC_SECRET).isEqualTo("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ");
    }

    @Test
    void matchesTheRfc6238TestVectors() {
        // RFC 6238 appendix B (SHA-1), last six of the eight-digit values
        assertThat(Totp.code(RFC_SECRET, 59L / 30)).isEqualTo("287082");
        assertThat(Totp.code(RFC_SECRET, 1111111109L / 30)).isEqualTo("081804");
        assertThat(Totp.code(RFC_SECRET, 1111111111L / 30)).isEqualTo("050471");
        assertThat(Totp.code(RFC_SECRET, 1234567890L / 30)).isEqualTo("005924");
        assertThat(Totp.code(RFC_SECRET, 2000000000L / 30)).isEqualTo("279037");
        assertThat(Totp.code(RFC_SECRET, 20000000000L / 30)).isEqualTo("353130");
    }

    @Test
    void acceptsTheCurrentAndAdjacentStepsOnly() {
        Instant now = Instant.ofEpochSecond(1111111111L);
        long step = now.getEpochSecond() / 30;
        assertThat(Totp.matchStep(RFC_SECRET, Totp.code(RFC_SECRET, step), now, null)).hasValue(step);
        assertThat(Totp.matchStep(RFC_SECRET, Totp.code(RFC_SECRET, step - 1), now, null)).hasValue(step - 1);
        assertThat(Totp.matchStep(RFC_SECRET, Totp.code(RFC_SECRET, step + 1), now, null)).hasValue(step + 1);
        assertThat(Totp.matchStep(RFC_SECRET, Totp.code(RFC_SECRET, step - 2), now, null)).isEmpty();
    }

    @Test
    void aCodeCannotBeUsedTwice() {
        Instant now = Instant.ofEpochSecond(1111111111L);
        long step = now.getEpochSecond() / 30;
        String code = Totp.code(RFC_SECRET, step);
        assertThat(Totp.matchStep(RFC_SECRET, code, now, step)).isEmpty();
        assertThat(Totp.matchStep(RFC_SECRET, code, now, step - 1)).hasValue(step);
    }

    @Test
    void malformedCodesAreRejected() {
        Instant now = Instant.ofEpochSecond(59);
        for (String bad : new String[] {null, "", "12345", "1234567", "abcdef", "28 082"}) {
            assertThat(Totp.matchStep(RFC_SECRET, bad, now, null)).isEmpty();
        }
    }

    @Test
    void generatedSecretsAreUsableAndDifferent() {
        String a = Totp.generateSecret();
        String b = Totp.generateSecret();
        assertThat(a).isNotEqualTo(b).hasSize(32).matches("[A-Z2-7]+");
        assertThat(Totp.code(a, 1)).matches("\\d{6}");
    }

    @Test
    void otpauthLinkCarriesIssuerAccountAndSecret() {
        String uri = Totp.otpauthUri("College DocVerify", "verifier@college.test", "ABCDEF234567");
        assertThat(uri).startsWith("otpauth://totp/College%20DocVerify:verifier%40college.test?secret=ABCDEF234567");
        assertThat(uri).contains("issuer=College%20DocVerify").contains("digits=6").contains("period=30");
    }
}