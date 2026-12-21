package com.pandora.app.navigation

import java.util.Base64

object RouteArgs {
    fun encode(value: String): String {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(Charsets.UTF_8))
    }

    fun decode(value: String): String {
        return try {
            String(Base64.getUrlDecoder().decode(value), Charsets.UTF_8)
        } catch (e: IllegalArgumentException) {
            value
        }
    }
}
