package cz.pmp.banka;

import android.content.*;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import java.io.*;
import java.util.*;

final class Statement {
  static List<String> details(Payment p) {
    return Arrays.asList(
        "Částka: " + Finance.money(Math.abs(p.amount)),
        "Protistrana: " + (p.party.isEmpty() ? "Ručně zadaný účet" : p.party),
        "Číslo účtu: " + p.number + "/" + p.bank,
        "Splatnost: " + Finance.date(p.due),
        "Variabilní symbol: " + dash(p.vs),
        "Specifický symbol: " + dash(p.ss),
        "Konstantní symbol: " + dash(p.ks),
        "Zpráva pro příjemce: " + dash(p.message),
        "Zpráva pro odesílatele: " + dash(p.note));
  }

  static String dash(String s) {
    return s.isEmpty() ? "—" : s;
  }

  static void write(Context ctx, Uri uri, String title, List<String> lines) throws IOException {
    Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    paint.setTextSize(12);
    paint.setColor(Screen.INK);
    PdfDocument doc = new PdfDocument();
    try {
      PdfDocument.Page page = null;
      int y = 0, num = 0;
      for (String line : lines) {
        String rest = line;
        do {
          if (page == null || y > 788) {
            if (page != null) doc.finishPage(page);
            page = doc.startPage(new PdfDocument.PageInfo.Builder(595, 842, ++num).create());
            Canvas c = page.getCanvas();
            paint.setTextSize(19);
            c.drawText(title, 36, 53, paint);
            paint.setTextSize(12);
            c.drawText(
                "BŘEH   /   ŠKOLNÍ DEMO                                      Strana " + num,
                36,
                78,
                paint);
            y = 112;
          }
          int len = paint.breakText(rest, true, 518, null);
          page.getCanvas().drawText(rest.substring(0, len), 36, y, paint);
          rest = rest.substring(len);
          y += 18;
        } while (!rest.isEmpty());
      }
      if (page != null) doc.finishPage(page);
      try (OutputStream out = ctx.getContentResolver().openOutputStream(uri, "wt")) {
        if (out == null) throw new IOException();
        doc.writeTo(out);
      }
    } finally {
      doc.close();
    }
  }
}
