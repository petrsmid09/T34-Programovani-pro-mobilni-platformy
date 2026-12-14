package cz.pmp.banka;

final class Bank {
  final String code, name;

  Bank(String value) {
    String[] parts = value.split("[|]", 2);
    code = parts[0];
    name = parts[1];
  }

  public String toString() {
    return code + "  ·  " + name;
  }
}
