package com.autoheal.demo.eval;

import static org.assertj.core.api.Assertions.assertThat;

import com.autoheal.demo.eval.CustomerProfileFormatter.CustomerProfile;
import org.junit.jupiter.api.Test;

class CustomerProfileFormatterTest {

  private final CustomerProfileFormatter formatter = new CustomerProfileFormatter();

  @Test
  void formatsLabelWhenMiddleNameAndCityAreNull() {
    CustomerProfile profile = new CustomerProfile("Ada", null, "Lovelace", null);
    assertThat(formatter.formatShippingLabel(profile)).isEqualTo("Ada Lovelace");
  }

  @Test
  void formatsFullLabelWhenAllFieldsPresent() {
    CustomerProfile profile = new CustomerProfile("Grace", "Brewster", "Hopper", "Arlington");
    assertThat(formatter.formatShippingLabel(profile))
        .isEqualTo("Grace Brewster Hopper - Arlington");
  }
}
