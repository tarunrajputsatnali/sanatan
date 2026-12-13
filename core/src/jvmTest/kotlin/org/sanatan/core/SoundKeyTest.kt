package org.sanatan.core

import org.sanatan.core.text.SoundKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SoundKeyTest {
    private fun same(hi: String, en: String) =
        assertEquals(SoundKey.ofLatin(en), SoundKey.ofHindi(hi), "$hi vs $en")

    @Test fun townsMatchTheirEnglishSpelling() {
        same("सतना", "Satna")
        same("रीवा", "Rewa")
        same("जबलपुर", "Jabalpur")
        same("छिंदवाड़ा", "Chhindwara")
        same("खड़गपुर", "Kharagpur")
        same("अंबाला", "Ambala")
        same("अम्बाला", "Ambala")
        same("उज्जैन", "Ujjain")
        same("कटनी", "Katni")
        same("मैहर", "Maihar")
        same("सीधी", "Sidhi")
        same("शहडोल", "Shahdol")
        same("इलाहाबाद", "Allahabad")
    }

    @Test fun partialHindiIsAPrefix() {
        assertTrue(SoundKey.ofLatin("Lucknow").startsWith(SoundKey.ofHindi("लखनऊ")))
        assertTrue(SoundKey.ofLatin("Satna").startsWith(SoundKey.ofHindi("सत")))
    }
}
