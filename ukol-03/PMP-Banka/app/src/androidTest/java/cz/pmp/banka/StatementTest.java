package cz.pmp.banka;

import static org.junit.Assert.*;

import android.content.Context;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.util.Collections;
import org.junit.Test;
import org.junit.runner.RunWith;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

@RunWith(AndroidJUnit4.class)
public class StatementTest {
  @Test
  public void longStatementHasReadablePages() throws Exception {
    Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
    File file = new File(ctx.getCacheDir(), "vypis.pdf");
    Statement.write(
        ctx, Uri.fromFile(file), "Výpis plateb", Collections.nCopies(100, "Příchozí · 125,50 Kč"));
    try (PdfRenderer pdf =
        new PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY))) {
      assertEquals(3, pdf.getPageCount());
      try (PdfRenderer.Page page = pdf.openPage(2)) {
        assertEquals(595, page.getWidth());
      }
    }
  }
}
