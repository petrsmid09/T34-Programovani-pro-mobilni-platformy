package cz.pmp.banka;

import androidx.room.*;

@Database(
    entities = {Account.class, Payment.class, Contact.class},
    version = 1,
    exportSchema = false)
public abstract class BankDb extends RoomDatabase {
  public abstract BankDao dao();
}
