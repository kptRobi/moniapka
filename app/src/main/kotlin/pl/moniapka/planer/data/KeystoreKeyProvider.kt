package pl.moniapka.planer.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Losowe hasło do bazy (32 bajty) jest owinięte kluczem AES-GCM z Android Keystore, którego nie da się
 * wyciągnąć z telefonu. Na dysku (poza kopią zapasową) leży tylko zaszyfrowane hasło.
 */
class KeystoreKeyProvider(
    context: Context,
    private val alias: String = "planer_db_wrap",
    fileName: String = "db.key",
) : DbKeyProvider {
    private val file = File(context.noBackupFilesDir, fileName)

    @Synchronized
    override fun passphrase(): String {
        if (file.exists()) return unwrap(file.readBytes())
        val raw = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val hex = raw.joinToString("") { "%02x".format(it) }
        file.writeBytes(wrap(hex.toByteArray(Charsets.US_ASCII)))
        return hex
    }

    private fun wrapKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(alias, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }

    private fun wrap(plain: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, wrapKey()) }
        return c.iv + c.doFinal(plain)
    }

    private fun unwrap(blob: ByteArray): String {
        val iv = blob.copyOfRange(0, 12)
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, wrapKey(), GCMParameterSpec(128, iv))
        }
        return String(c.doFinal(blob, 12, blob.size - 12), Charsets.US_ASCII)
    }
}
