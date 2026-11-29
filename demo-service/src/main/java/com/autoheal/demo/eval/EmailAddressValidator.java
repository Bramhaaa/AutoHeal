package com.autoheal.demo.eval;

public class EmailAddressValidator {

  public boolean isValid(String email) {
    if (email == null || email.isBlank() || email.contains(" ") || email.contains("..")) {
      return false;
    }
    int atIndex = email.indexOf('@');
    if (atIndex <= 0 || atIndex != email.lastIndexOf('@')) {
      return false;
    }
    String local = email.substring(0, atIndex);
    String domain = email.substring(atIndex + 1);
    if (local.startsWith(".") || local.endsWith(".")) {
      return false;
    }
    int dotIndex = domain.indexOf('.');
    return dotIndex > 0 && dotIndex < domain.length() - 1;
  }
}
