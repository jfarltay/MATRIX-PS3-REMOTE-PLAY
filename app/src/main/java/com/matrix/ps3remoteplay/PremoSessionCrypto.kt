package com.matrix.ps3remoteplay

import android.util.Base64
import java.security.GeneralSecurityException
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * PREMO session authentication primitives.
 *
 * Inputs must come from a legitimately registered device and a real PS3
 * session response. This class does not perform registration and does not
 * invent PSPID, pkey, MAC, nonce, or packet framing.
 */
object PremoSessionCrypto {
    private val sessionKey0 = byteArrayOf(
        0xD1.toByte(), 0xB2.toByte(), 0x12, 0xEB.toByte(),
        0x73, 0x86.toByte(), 0x6C, 0x7B,
        0x12, 0xA7.toByte(), 0x5E, 0x0C,
        0x04, 0xC6.toByte(), 0xB8.toByte(), 0x91.toByte()
    )

    private val sessionKey2 = byteArrayOf(
        0x65, 0x2D, 0x8C.toByte(), 0x90.toByte(),
        0xDE.toByte(), 0x87.toByte(), 0x17, 0xCF.toByte(),
        0x4F, 0xB3.toByte(), 0xD8.toByte(), 0xD3.toByte(),
        0x01, 0x79, 0x6B, 0x59
    )

    /**
     * Creates the documented PREMO-Auth value for an established session.
     *
     * @param pkey 16-byte secret obtained from successful device registration.
     * @param nonce 16-byte nonce returned by the PS3 session response.
     * @param deviceMac 6-byte registered client MAC address.
     */
    @Throws(GeneralSecurityException::class)
    fun createAuthHeader(
        pkey: ByteArray,
        nonce: ByteArray,
        deviceMac: ByteArray
    ): String {
        require(pkey.size == 16) { "PREMO pkey must be exactly 16 bytes" }
        require(nonce.size == 16) { "PREMO nonce must be exactly 16 bytes" }
        require(deviceMac.size == 6) { "Registered device MAC must be exactly 6 bytes" }

        val aesKey = xor16(pkey, sessionKey0)
        val aesIv = xor16(nonce, sessionKey2)
        val plain = ByteArray(16)
        deviceMac.copyInto(plain, destinationOffset = 0)

        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(aesKey, "AES"),
            IvParameterSpec(aesIv)
        )
        val encrypted = cipher.doFinal(plain)
        return Base64.encodeToString(encrypted, Base64.NO_WRAP)
    }

    private fun xor16(left: ByteArray, right: ByteArray): ByteArray =
        ByteArray(16) { index -> (left[index].toInt() xor right[index].toInt()).toByte() }
}
