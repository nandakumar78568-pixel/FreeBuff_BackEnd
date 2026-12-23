package com.college.docverify.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.college.docverify.common.error.DocVerifyException;
import org.junit.jupiter.api.Test;

class ContactIdentifierTest {

    @Test
    void emailIsLowerCasedAndTrimmed() {
        ContactIdentifier id = ContactIdentifier.parse("  Asha.K@Example.COM ");
        assertThat(id.value()).isEqualTo("asha.k@example.com");
        assertThat(id.email()).isTrue();
    }

    @Test
    void tenDigitIndianMobileGetsCountryCode() {
        assertThat(ContactIdentifier.parse("98765 43210").value()).isEqualTo("+919876543210");
        assertThat(ContactIdentifier.parse("+91-98765-43210").value()).isEqualTo("+919876543210");
    }

    @Test
    void sameMobileInTwoWritingsIsTheSameAccount() {
        assertThat(ContactIdentifier.parse("9876543210")).isEqualTo(ContactIdentifier.parse("+919876543210"));
    }

    @Test
    void garbageIsRejected() {
        for (String bad : new String[] {null, "", "  ", "abc", "12345", "a@b", "5876543210"}) {
            assertThatThrownBy(() -> ContactIdentifier.parse(bad)).isInstanceOf(DocVerifyException.class);
        }
    }

    @Test
    void maskedFormHidesMostOfTheValue() {
        assertThat(ContactIdentifier.parse("asha@example.com").masked()).isEqualTo("a***@example.com");
        assertThat(ContactIdentifier.parse("9876543210").masked()).isEqualTo("*********3210");
    }
}
