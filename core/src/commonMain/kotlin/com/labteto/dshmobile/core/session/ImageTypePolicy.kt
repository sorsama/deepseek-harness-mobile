package com.labteto.dshmobile.core.session

/**
 * The type the host should be told about for a picked picture, or null when it takes none of what
 * the bytes are.
 *
 * The bytes decide, not the picker. A gallery or a "Files" provider routinely reports no type at
 * all, reports a wildcard, or reports `image/png` over WebP bytes, and a screenshot the host would
 * have taken is refused over a type the file never had. `BitmapFactory` has already said what the
 * picture really is; when the host's own list names that, it is the answer, whatever the provider
 * claimed. A picture the host names nowhere has to be re-encoded before it can be sent at all.
 *
 * @param detected what the bytes themselves decode as, or null when they did not decode.
 * @param accepted the host's own media types, as its `imageLimits` projection reports them.
 * @returns the host's spelling of the type, or null when re-encoding is the only way in.
 */
fun imageTypeForHost(detected: String?, accepted: Collection<String>): String? {
    val sniffed = detected?.trim()?.lowercase().orEmpty()
    if (sniffed.isEmpty()) return null
    return accepted.firstOrNull { it.trim().lowercase() == sniffed }
}
