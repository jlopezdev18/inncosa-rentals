package com.inncosa.rentals.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inncosa.rentals.auth.service.PasswordPolicy;
import com.inncosa.rentals.auth.service.SecureTokens;
import com.inncosa.rentals.shared.error.BadRequestException;
import com.inncosa.rentals.shared.phone.PhoneNumber;
import org.junit.jupiter.api.Test;

class PasswordPolicyTest {
    @Test
    void phonesAreNormalizedToEightHonduranDigits() {
        assertThat(PhoneNumber.normalize("+504 9999-0000")).isEqualTo("99990000");
        assertThat(PhoneNumber.normalize("9999 0000")).isEqualTo("99990000");
        assertThat(PhoneNumber.normalize("50499990000")).isEqualTo("99990000");
        assertThat(PhoneNumber.normalize("999900")).isNull();
        assertThat(PhoneNumber.format("99990000")).isEqualTo("9999-0000");
    }

    @Test
    void passwordsNeedEightCharactersAndCannotBeThePhone() {
        assertThatThrownBy(() -> PasswordPolicy.check("corta", "99990000")).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> PasswordPolicy.check("        ", "99990000")).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> PasswordPolicy.check("9999-0000", "99990000")).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> PasswordPolicy.check("x".repeat(73), "99990000")).isInstanceOf(BadRequestException.class);
        assertThatCode(() -> PasswordPolicy.check("9999-0000a", "99990000")).doesNotThrowAnyException();
        assertThatCode(() -> PasswordPolicy.check("ferreteria", "99990000")).doesNotThrowAnyException();
    }

    @Test
    void temporaryPasswordsAvoidLookalikeCharacters() {
        String password = SecureTokens.temporaryPassword();
        assertThat(password).matches("[a-z2-9]{5}-[a-z2-9]{5}").doesNotContain("0", "1", "l", "o", "i");
        assertThat(SecureTokens.hash("abc")).hasSize(64);
    }
}
