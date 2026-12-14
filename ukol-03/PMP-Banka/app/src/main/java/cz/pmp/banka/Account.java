package cz.pmp.banka;

import androidx.annotation.NonNull;
import androidx.room.*;

@Entity
public class Account {
  @PrimaryKey @NonNull public String login = "";
  public String hash, number, bank, holder;
  public long balance;
}
