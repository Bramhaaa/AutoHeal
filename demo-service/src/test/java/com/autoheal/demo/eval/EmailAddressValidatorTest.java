package com.autoheal.demo.eval;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class EmailAddressValidatorTest {

  private final EmailAddressValidator validator = new EmailAddressValidator();

  @Test
  void acceptsStandardEmailsAndRejectsConsecutiveDotsAndMalformedDomains() {
    assertThat(validator.isValid("alice.smith@example.com")).isTrue();
    assertThat(validator.isValid("alice..smith@example.com")).isFalse();
    assertThat(validator.isValid("alice@localhost")).isFalse();
    assertThat(validator.isValid("alice@example.")).isFalse();
  }
}
