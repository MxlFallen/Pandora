package com.pandora.app.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class RouteArgsTest {
    @Test
    fun preservesSpecialCharacters() {
        val values = listOf(
            "/storage/emulated/0/100% + #?.txt",
            "content://com.android.externalstorage.documents/tree/primary%3ADownload",
            "/storage/ABCD-1234/Música/ação.html"
        )
        values.forEach { value ->
            assertEquals(value, RouteArgs.decode(RouteArgs.encode(value)))
        }
    }
}
