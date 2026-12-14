package cz.pmp.banka;

import androidx.annotation.NonNull;
import androidx.room.*;
import java.io.Serializable;

@Entity(indices = @Index("owner"))
public class Payment implements Serializable {
  @PrimaryKey @NonNull public String id = "";
  public String owner,
      number,
      bank,
      party,
      vs = "",
      ss = "",
      ks = "",
      message = "",
      note = "",
      due,
      booked;
  // Signed amount in haléře, negative for outgoing transfers.
  public long amount;
}
