package cz.pmp.banka;

import androidx.room.*;
import java.util.List;

@Dao
public interface BankDao {
  @Query("SELECT * FROM Account WHERE login=:login")
  Account account(String login);

  @Query("SELECT * FROM Contact WHERE owner=:owner ORDER BY name")
  List<Contact> contacts(String owner);

  @Query(
      "SELECT * FROM Payment WHERE owner=:owner AND booked BETWEEN :start AND :end AND"
          + " (:direction=0 OR (:direction=1 AND amount>0) OR (:direction=-1 AND amount<0)) ORDER"
          + " BY booked DESC, rowid DESC")
  List<Payment> history(String owner, String start, String end, int direction);

  @Query("SELECT * FROM Payment WHERE id=:id AND owner=:owner")
  Payment receipt(String owner, String id);

  @Query(
      "UPDATE Account SET balance=balance-:cost WHERE login=:owner AND balance>=:cost AND :cost>0")
  int debit(String owner, long cost);

  @Insert
  void insert(Account account);

  @Insert
  void insert(Payment payment);

  @Insert
  void insert(Contact contact);
}
