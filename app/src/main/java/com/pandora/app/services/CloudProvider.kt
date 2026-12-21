package com.pandora.app.services

interface CloudProvider {
    val id: String
    val displayName: String
    val connected: Boolean
}

object CloudRegistry {
    val providers: List<CloudProvider> = emptyList()
}
