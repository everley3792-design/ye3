// File: app/src/main/java/app/everley/lifaos/net/Safe.kt
package app.everley.lifaos.net

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** 金鑰和權杖：用手機硬體保險箱裡的鑰匙加密，不進備份檔。解不開（換手機、清過保險箱）就當作沒放。 */
object Safe {
    private const val ALIAS = "lifa_safe"
    private fun p(c: Context) = c.getSharedPreferences("lifa_safe", Context.MODE_PRIVATE)
    private fun lock(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply { init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build()) }.generateKey()
    }
    /** @return 有沒有放好；保險箱不能用的時候不會偷偷存成明文 */
    fun put(c: Context, k: String, v: String): Boolean {
        if (v.isBlank()) { p(c).edit().remove(k).apply(); return true }
        return runCatching { val x = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, lock()) }; p(c).edit().putString(k, Base64.encodeToString(x.iv, Base64.NO_WRAP) + "." + Base64.encodeToString(x.doFinal(v.toByteArray()), Base64.NO_WRAP)).apply() }.isSuccess
    }
    fun get(c: Context, k: String): String = p(c).getString(k, null)?.let { s -> runCatching { val (a, b) = s.split('.'); val x = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, lock(), GCMParameterSpec(128, Base64.decode(a, Base64.NO_WRAP))) }; String(x.doFinal(Base64.decode(b, Base64.NO_WRAP))) }.getOrNull() }.orEmpty()
}
