package pl.moniapka.planer.screen

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.ByteArrayOutputStream
import pl.moniapka.engine.TextRecognizer

/** Prostokąt zaczernienia w ułamkach rozmiaru obrazu (0..1), żeby nie zależał od skali podglądu. */
data class Blackout(val left: Float, val top: Float, val right: Float, val bottom: Float)

object Images {
    /** Dekoduje obraz z pamięci, zmniejszając go do [maxSide] px (OCR i wysyłka nie potrzebują więcej). Nic nie zapisuje na dysk. */
    fun decode(bytes: ByteArray, maxSide: Int = 1600): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    /** Kopia obrazu z czarnymi prostokątami; oryginał zostaje bez zmian. */
    fun blackOut(src: Bitmap, rects: List<Blackout>): Bitmap {
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        val paint = Paint().apply { color = Color.BLACK; style = Paint.Style.FILL }
        rects.forEach {
            c.drawRect(RectF(it.left * out.width, it.top * out.height, it.right * out.width, it.bottom * out.height), paint)
        }
        return out
    }

    fun jpeg(bitmap: Bitmap, quality: Int = 85): ByteArray =
        ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()
}

/** OCR ML Kit (alfabet łaciński, w tym polskie znaki). Działa lokalnie i offline; wywołuj poza głównym wątkiem. */
class MlKitTextRecognizer : TextRecognizer {
    override fun recognize(image: ByteArray): String {
        val bitmap = Images.decode(image) ?: return ""
        val client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            return Tasks.await(client.process(InputImage.fromBitmap(bitmap, 0))).text
        } finally {
            client.close()
        }
    }
}
