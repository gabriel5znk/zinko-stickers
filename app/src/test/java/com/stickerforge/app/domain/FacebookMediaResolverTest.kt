package com.stickerforge.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FacebookMediaResolverTest {

    @Test
    fun testFacebookUrlDetection() {
        assertTrue(FacebookMediaResolver.isFacebookUrl("https://www.facebook.com/reel/1234567890"))
        assertTrue(FacebookMediaResolver.isFacebookUrl("https://m.facebook.com/watch/?v=987654321"))
        assertTrue(FacebookMediaResolver.isFacebookUrl("https://fb.watch/abcDEF123/"))
        assertTrue(FacebookMediaResolver.isFacebookUrl("https://www.facebook.com/share/r/12345/"))
        assertFalse(FacebookMediaResolver.isFacebookUrl("https://www.instagram.com/reel/abc/"))
        assertFalse(FacebookMediaResolver.isFacebookUrl("not a url"))
    }

    @Test
    fun testUniversalMediaResolverDetectsFacebookWithLikeEmoji() {
        val platform = UniversalMediaResolver.detectPlatform("https://www.facebook.com/reel/123456")
        assertEquals(SocialPlatform.FACEBOOK, platform)
        assertEquals("\uD83D\uDC4D", platform.defaultEmoji)
    }
}
