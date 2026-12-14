package cz.pmp.banka;

import android.content.Context;
import android.util.Base64;
import androidx.room.Room;
import java.security.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class Repository {
  static final ExecutorService io = Executors.newSingleThreadExecutor();
  private static Repository instance;
  private final BankDb db;
  private final BankDao dao;

  static synchronized Repository get(Context ctx) {
    if (instance == null) instance = new Repository(ctx.getApplicationContext());
    return instance;
  }

  private Repository(Context ctx) {
    db = Room.databaseBuilder(ctx, BankDb.class, "breh.db").build();
    dao = db.dao();
  }

  private byte[] derive(String pass, byte[] salt) {
    try {
      PBEKeySpec spec = new PBEKeySpec(pass.toCharArray(), salt, 100000, 256);
      try {
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .getEncoded();
      } finally {
        spec.clearPassword();
      }
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException(e);
    }
  }

  Account login(String name, String pass) {
    if (dao.account("student") == null) db.runInTransaction(this::seed);
    Account a = dao.account(name);
    if (a == null) return null;
    String[] stored = a.hash.split(":");
    byte[] actual = derive(pass, Base64.decode(stored[0], 0));
    return MessageDigest.isEqual(actual, Base64.decode(stored[1], 0)) ? a : null;
  }

  private void seed() {
    Account a = new Account();
    a.login = "student";
    a.holder = "Alex Novák";
    a.number = "123456789";
    a.bank = "2010";
    a.balance = 2458000;
    byte[] salt = new byte[16];
    new SecureRandom().nextBytes(salt);
    a.hash =
        Base64.encodeToString(salt, 2) + ":" + Base64.encodeToString(derive("Banka123", salt), 2);
    dao.insert(a);
    sample(a, "Ateliér Linie", "123456789", "0800", 2800000, 6, "Odměna za projekt");
    sample(a, "Knihkupectví List", "19-2000145399", "0100", -142000, 3, "Objednávka knih");
    sample(a, "Studio Pohyb", "670100-2200000001", "5500", -200000, 1, "Kurz tance");
  }

  private void sample(
      Account a, String name, String number, String bank, long amount, int days, String msg) {
    Contact c = new Contact();
    c.owner = a.login;
    c.name = name;
    c.number = number;
    c.bank = bank;
    dao.insert(c);
    Payment p = new Payment();
    p.id = UUID.randomUUID().toString();
    p.owner = a.login;
    p.party = name;
    p.number = number;
    p.bank = bank;
    p.amount = amount;
    p.message = msg;
    p.booked = p.due = LocalDate.now().minusDays(days).toString();
    dao.insert(p);
  }

  Account account(String owner) {
    return dao.account(owner);
  }

  List<Contact> contacts(String owner) {
    return dao.contacts(owner);
  }

  List<Payment> history(String owner, String start, String end, int direction) {
    return dao.history(owner, start, end, direction);
  }

  Payment receipt(String owner, String id) {
    return dao.receipt(owner, id);
  }

  Payment send(Payment p) {
    return db.runInTransaction(
        (Callable<Payment>)
            () -> {
              Payment prior = dao.receipt(p.owner, p.id);
              if (prior != null) return prior;
              if (LocalDate.parse(p.due).isBefore(LocalDate.now()))
                throw new IllegalArgumentException("Datum splatnosti již uplynulo.");
              if (p.amount >= 0 || dao.debit(p.owner, Math.negateExact(p.amount)) != 1)
                throw new IllegalArgumentException("Na účtu není dostatek prostředků.");
              p.booked = LocalDate.now().toString();
              dao.insert(p);
              return p;
            });
  }
}
