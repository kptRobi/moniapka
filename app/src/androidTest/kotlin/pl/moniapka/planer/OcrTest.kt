package pl.moniapka.planer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.moniapka.planer.screen.MlKitTextRecognizer

/** Prawdziwy ML Kit na emulatorze: tekst narysowany na obrazie musi zostać odczytany lokalnie, bez sieci. */
class OcrTest {
    @Test fun odczytujeTekstZObrazuNaTelefonie() {
        val bmp = Bitmap.createBitmap(900, 260, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)
        val paint = Paint().apply { color = Color.BLACK; textSize = 72f; isAntiAlias = true }
        c.drawText("Wtorek 14:30 Kontrola", 30f, 100f, paint)
        c.drawText("Piatek 18:00 Taniec", 30f, 200f, paint)
        val png = ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        val text = MlKitTextRecognizer().recognize(png).lowercase()
        assertTrue("odczytano: $text", text.contains("kontrola") && text.contains("taniec"))
    }
}
