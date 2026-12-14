package cz.pmp.banka;

import androidx.annotation.NonNull;
import androidx.room.*;

@Entity(primaryKeys = {"owner", "number", "bank"})
public class Contact {
  @NonNull public String owner = "", number = "", bank = "";
  public String name;

  public String toString() {
    return name + "  ·  " + number + "/" + bank;
  }
}
