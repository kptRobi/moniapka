package pl.moniapka.planer.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Mały sekret (np. klucz API) zaszyfrowany kluczem z Android Keystore; poza kopią zapasową. */
interface SecretStore {
    fun get(): String?
    fun put(value: String)
    fun clear()
}

class KeystoreSecretStore(
    context: Context,
    private val alias: String = "planer_secret_wrap",
    fileName: String = "gemini.key",
) : SecretStore {
    private val file = File(context.noBackupFilesDir, fileName)

    @Synchronized override fun get(): String? = if (file.exists()) unwrap(file.readBytes()) else null
    @Synchronized override fun put(value: String) { file.writeBytes(wrap(value.toByteArray(Charsets.UTF_8))) }
    @Synchronized override fun clear() { file.delete() }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(alias, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build(),
        )
        return gen.generateKey()
    }

    private fun wrap(plain: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        return c.iv + c.doFinal(plain)
    }

    private fun unwrap(blob: ByteArray): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, blob.copyOfRange(0, 12)))
        }
        return String(c.doFinal(blob, 12, blob.size - 12), Charsets.UTF_8)
    }
}
