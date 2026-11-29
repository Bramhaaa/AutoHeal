package com.autoheal.demo.eval;

public class CustomerProfileFormatter {

  public record CustomerProfile(String firstName, String middleName, String lastName, String city) {}

  public String formatShippingLabel(CustomerProfile profile) {
    if (profile == null) {
      throw new IllegalArgumentException("profile must not be null");
    }
    StringBuilder sb = new StringBuilder(profile.firstName().trim());
    if (profile.middleName() != null && !profile.middleName().isBlank()) {
      sb.append(' ').append(profile.middleName().trim());
    }
    sb.append(' ').append(profile.lastName().trim());
    if (profile.city() != null && !profile.city().isBlank()) {
      sb.append(" - ").append(profile.city().trim());
    }
    return sb.toString();
  }
}
