package com.example

import com.example.data.prefs.GlassMaterial
import com.example.privacy.VaultCrypto
import com.example.ui.theme.LiquidGlassRegistry
import com.example.ui.theme.ThemeCatalog
import com.example.wallpaper.WallpaperCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Mark31CoreUnitTest {

    @Test
    fun vaultCrypto_hashesAndVerifiesWithSaltedPbkdf2() {
        val salt = VaultCrypto.generateSaltBase64()
        val hash = VaultCrypto.hashSecret("mark31-secret", salt)
        assertTrue(VaultCrypto.verifySecret("mark31-secret", salt, hash))
        assertFalse(VaultCrypto.verifySecret("wrong-secret", salt, hash))
        assertEquals(0L, VaultCrypto.computeLockoutMs(2, nowMs = 1_000L))
        assertEquals(16_000L, VaultCrypto.computeLockoutMs(3, nowMs = 1_000L))
        assertEquals(31_000L, VaultCrypto.computeLockoutMs(4, nowMs = 1_000L))
    }

    @Test
    fun glassMaterialsAndThemeCatalog_exposeAllEightMaterials() {
        assertEquals(8, GlassMaterial.entries.size)
        GlassMaterial.entries.forEach { material ->
            val tokens = LiquidGlassRegistry.tokensFor(material)
            assertTrue(tokens.borderWidth.value > 0f)
        }
        assertTrue(ThemeCatalog.presets.size >= 5)
        assertTrue(WallpaperCatalog.entries.none { it.category.equals("DMR", ignoreCase = true) })
    }
}
