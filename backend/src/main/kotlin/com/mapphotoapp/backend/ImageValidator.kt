package com.mapphotoapp.backend

private const val MAX_IMAGE_WIDTH = 12_000
private const val MAX_IMAGE_HEIGHT = 12_000
private const val MAX_IMAGE_PIXELS = 80_000_000L

data class ValidatedImageInfo(
    val contentType: String,
    val width: Int,
    val height: Int
)

fun validateImageBytes(contentType: String, bytes: ByteArray): ValidatedImageInfo {
    val declaredType = contentType.substringBefore(";").trim().lowercase()
    val detected = detectImage(bytes)
        ?: validationError("Uploaded file is not a supported image.", ErrorCodes.UPLOAD_INVALID_IMAGE)

    if (declaredType !in ALLOWED_IMAGE_TYPES) {
        validationError("Only jpeg, png, webp and gif images are allowed.", ErrorCodes.UPLOAD_IMAGE_TYPE_UNSUPPORTED)
    }
    if (declaredType != detected.contentType) {
        validationError("Image content type does not match file bytes.", ErrorCodes.UPLOAD_IMAGE_TYPE_MISMATCH)
    }

    val pixels = detected.width.toLong() * detected.height.toLong()
    if (detected.width <= 0 || detected.height <= 0 || detected.width > MAX_IMAGE_WIDTH ||
        detected.height > MAX_IMAGE_HEIGHT || pixels > MAX_IMAGE_PIXELS
    ) {
        validationError("Image dimensions are too large.", ErrorCodes.UPLOAD_IMAGE_PIXELS_TOO_LARGE)
    }

    return detected
}

private fun detectImage(bytes: ByteArray): ValidatedImageInfo? {
    return detectPng(bytes)
        ?: detectJpeg(bytes)
        ?: detectGif(bytes)
        ?: detectWebp(bytes)
}

private fun detectPng(bytes: ByteArray): ValidatedImageInfo? {
    val signature = byteArrayOf(-119, 80, 78, 71, 13, 10, 26, 10)
    if (bytes.size < 24 || !bytes.startsWith(signature)) return null
    return ValidatedImageInfo(
        contentType = "image/png",
        width = readIntBE(bytes, 16),
        height = readIntBE(bytes, 20)
    )
}

private fun detectGif(bytes: ByteArray): ValidatedImageInfo? {
    if (bytes.size < 10) return null
    val header = bytes.copyOfRange(0, 6).decodeToString()
    if (header != "GIF87a" && header != "GIF89a") return null
    return ValidatedImageInfo(
        contentType = "image/gif",
        width = readShortLE(bytes, 6),
        height = readShortLE(bytes, 8)
    )
}

private fun detectJpeg(bytes: ByteArray): ValidatedImageInfo? {
    if (bytes.size < 4 || bytes[0] != 0xFF.toByte() || bytes[1] != 0xD8.toByte()) return null
    var index = 2
    while (index + 9 < bytes.size) {
        if (bytes[index] != 0xFF.toByte()) {
            index += 1
            continue
        }
        val marker = bytes[index + 1].toInt() and 0xFF
        index += 2
        if (marker == 0xD8 || marker == 0xD9) continue
        if (index + 1 >= bytes.size) return null
        val length = readShortBE(bytes, index)
        if (length < 2 || index + length > bytes.size) return null
        if (marker in JPEG_SOF_MARKERS && length >= 7) {
            return ValidatedImageInfo(
                contentType = "image/jpeg",
                height = readShortBE(bytes, index + 3),
                width = readShortBE(bytes, index + 5)
            )
        }
        index += length
    }
    return null
}

private fun detectWebp(bytes: ByteArray): ValidatedImageInfo? {
    if (bytes.size < 30 || bytes.copyOfRange(0, 4).decodeToString() != "RIFF" ||
        bytes.copyOfRange(8, 12).decodeToString() != "WEBP"
    ) {
        return null
    }

    return when (bytes.copyOfRange(12, 16).decodeToString()) {
        "VP8X" -> ValidatedImageInfo(
            contentType = "image/webp",
            width = 1 + read24LE(bytes, 24),
            height = 1 + read24LE(bytes, 27)
        )
        "VP8L" -> {
            if (bytes.size < 25 || (bytes[20].toInt() and 0xFF) != 0x2F) return null
            val b1 = bytes.u8(21)
            val b2 = bytes.u8(22)
            val b3 = bytes.u8(23)
            val b4 = bytes.u8(24)
            ValidatedImageInfo(
                contentType = "image/webp",
                width = 1 + (((b2 and 0x3F) shl 8) or b1),
                height = 1 + (((b4 and 0x0F) shl 10) or (b3 shl 2) or ((b2 and 0xC0) shr 6))
            )
        }
        "VP8 " -> {
            if (bytes.size < 30 || bytes[23] != 0x9D.toByte() || bytes[24] != 0x01.toByte() || bytes[25] != 0x2A.toByte()) {
                return null
            }
            ValidatedImageInfo(
                contentType = "image/webp",
                width = readShortLE(bytes, 26) and 0x3FFF,
                height = readShortLE(bytes, 28) and 0x3FFF
            )
        }
        else -> null
    }
}

private fun ByteArray.startsWith(prefix: ByteArray): Boolean {
    if (size < prefix.size) return false
    return prefix.indices.all { this[it] == prefix[it] }
}

private fun ByteArray.u8(index: Int): Int = this[index].toInt() and 0xFF

private fun readShortBE(bytes: ByteArray, offset: Int): Int =
    (bytes.u8(offset) shl 8) or bytes.u8(offset + 1)

private fun readShortLE(bytes: ByteArray, offset: Int): Int =
    bytes.u8(offset) or (bytes.u8(offset + 1) shl 8)

private fun readIntBE(bytes: ByteArray, offset: Int): Int =
    (bytes.u8(offset) shl 24) or (bytes.u8(offset + 1) shl 16) or (bytes.u8(offset + 2) shl 8) or bytes.u8(offset + 3)

private fun read24LE(bytes: ByteArray, offset: Int): Int =
    bytes.u8(offset) or (bytes.u8(offset + 1) shl 8) or (bytes.u8(offset + 2) shl 16)

private val JPEG_SOF_MARKERS = setOf(
    0xC0, 0xC1, 0xC2, 0xC3, 0xC5, 0xC6, 0xC7, 0xC9, 0xCA, 0xCB, 0xCD, 0xCE, 0xCF
)

private val ALLOWED_IMAGE_TYPES = setOf(
    "image/jpeg",
    "image/png",
    "image/webp",
    "image/gif"
)
