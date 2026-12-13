package org.sanatan.core.text

/**
 * A rough "sound key" for matching a place name typed in Hindi (Devanagari) against its English spelling,
 * for the many towns that have no Hindi name in the city list. Both spellings are reduced to their consonants,
 * with similar sounds merged (aspirated and plain, retroflex and dental, sh and s, v and w), so that
 * सतना and "Satna" both give "stn". Vowels are dropped because Hindi and English spell them too differently.
 */
object SoundKey {
    private val hindi: Map<Char, Char> = buildMap {
        "कखगघ".zip("kkgg").forEach { (c, k) -> put(c, k) }
        put('ङ', 'n')
        "चछजझ".zip("ccjj").forEach { (c, k) -> put(c, k) }
        put('ञ', 'n')
        "टठडढण".zip("ttddn").forEach { (c, k) -> put(c, k) }
        "तथदधन".zip("ttddn").forEach { (c, k) -> put(c, k) }
        "पफबभम".zip("ppbbm").forEach { (c, k) -> put(c, k) }
        put('र', 'r'); put('ल', 'l'); put('ळ', 'l'); put('व', 'v')
        put('श', 's'); put('ष', 's'); put('स', 's'); put('ह', 'h')
        put('क़', 'k'); put('ख़', 'k'); put('ग़', 'g'); put('ज़', 'j')
        put('ड़', 'r'); put('ढ़', 'r'); put('फ़', 'p')
        put('ं', 'n') // anusvara
        put('ऋ', 'r'); put('ृ', 'r')
    }

    fun isDevanagari(text: String) = text.any { it in 'ऀ'..'ॿ' }

    /** The key of a name written in Devanagari. */
    fun ofHindi(text: String): String {
        val out = StringBuilder()
        for (ch in text) {
            if (ch == '़') { // nukta: ड़ and ढ़ sound like r
                if (out.isNotEmpty() && out.last() == 'd') out.setCharAt(out.length - 1, 'r')
                continue
            }
            hindi[ch]?.let { out.append(it) }
        }
        return tidy(out)
    }

    /** The key of a name written in Latin letters. */
    fun ofLatin(text: String): String {
        val s = text.lowercase()
        val out = StringBuilder()
        var prevConsonant = false
        for (i in s.indices) {
            val ch = s[i]
            val next = s.getOrNull(i + 1)
            val k: String? = when (ch) {
                'a', 'e', 'i', 'o', 'u', 'y', 'á', 'é', 'í', 'ó', 'ú' -> { prevConsonant = false; null }
                'h' -> if (prevConsonant) null else "h"
                'c' -> if (next == 'h') "c" else "k"
                'q' -> "k"
                'f' -> "p"
                'z' -> "j"
                'w' -> "v"
                'x' -> "ks"
                in 'a'..'z' -> ch.toString()
                else -> { prevConsonant = false; null }
            }
            if (k != null) { out.append(k); prevConsonant = true }
        }
        return tidy(out)
    }

    /** Joins repeated letters (tt, ll) and treats m before b or p as n (Ambala, अंबाला, अम्बाला). */
    private fun tidy(sb: StringBuilder): String {
        val out = StringBuilder()
        for (i in sb.indices) {
            var c = sb[i]
            if (c == 'm' && sb.getOrNull(i + 1).let { it == 'b' || it == 'p' }) c = 'n'
            if (out.isEmpty() || out.last() != c) out.append(c)
        }
        return out.toString()
    }
}
