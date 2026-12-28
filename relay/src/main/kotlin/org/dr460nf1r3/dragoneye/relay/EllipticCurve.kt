package org.dr460nf1r3.dragoneye.relay

import java.math.BigInteger
import java.security.AlgorithmParameters
import java.security.InvalidKeyException
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.interfaces.ECPublicKey
import java.security.spec.ECFieldFp
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECParameterSpec
import java.security.spec.ECPoint
import java.security.spec.ECPublicKeySpec
import java.util.Base64

private const val NAME = "secp256r1"
private const val COORDINATE = 32
private const val UNCOMPRESSED: Byte = 4
private val CURVE =
    AlgorithmParameters.getInstance("EC").run {
        init(ECGenParameterSpec(NAME))
        getParameterSpec(ECParameterSpec::class.java)
    }
internal val BASE64_URL: Base64.Encoder = Base64.getUrlEncoder().withoutPadding()

/** Keys on the curve P-256, which Web Push uses for the encryption and for the signature. */
internal fun generateKeys(): KeyPair =
    KeyPairGenerator.getInstance("EC").run {
        initialize(ECGenParameterSpec(NAME))
        generateKeyPair()
    }

/** Reads the uncompressed form in base64url, and fails with an [InvalidKeyException] for a point off the curve. */
internal fun pointOf(text: String): ECPublicKey {
    val bytes = Base64.getUrlDecoder().decode(text)
    if (bytes.size != 1 + 2 * COORDINATE || bytes[0] != UNCOMPRESSED) throw InvalidKeyException("No uncompressed point")
    val point =
        ECPoint(
            BigInteger(1, bytes.copyOfRange(fromIndex = 1, toIndex = 1 + COORDINATE)),
            BigInteger(1, bytes.copyOfRange(fromIndex = 1 + COORDINATE, toIndex = bytes.size)),
        )
    if (!point.isOnCurve()) throw InvalidKeyException("The point is not on the curve")
    return KeyFactory.getInstance("EC").generatePublic(ECPublicKeySpec(point, CURVE)) as ECPublicKey
}

internal fun ECPublicKey.toBytes(): ByteArray =
    byteArrayOf(UNCOMPRESSED) + w.affineX.toFixedSize() + w.affineY.toFixedSize()

private fun ECPoint.isOnCurve(): Boolean {
    val prime = (CURVE.curve.field as ECFieldFp).p
    val right = affineX.pow(3) + CURVE.curve.a * affineX + CURVE.curve.b
    return affineX < prime && affineY < prime && (affineY.pow(2) - right).mod(prime) == BigInteger.ZERO
}

private fun BigInteger.toFixedSize(): ByteArray =
    toByteArray().let { bytes ->
        ByteArray(COORDINATE - bytes.size.coerceAtMost(COORDINATE)) + bytes.takeLast(COORDINATE)
    }
