package pe.edu.unigestion.app_alumno.util

import java.security.MessageDigest

/**
 * Utilidad criptográfica para hasheo de contraseñas y firmas de seguridad (RNF-04 / Ley 29733).
 */
object HashUtil {
    fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
