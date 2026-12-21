package com.pandora.app.navigation

sealed class PandoraRoute(val route: String) {
    data object Home : PandoraRoute("home")
    data object Explorer : PandoraRoute("explorer")
    data object Gallery : PandoraRoute("gallery")
    data object Library : PandoraRoute("library")
    data object Music : PandoraRoute("music")
    data object Images : PandoraRoute("images")
    data object Video : PandoraRoute("video")
    data object Converter : PandoraRoute("converter")
    data object Archives : PandoraRoute("archives")
    data object Apps : PandoraRoute("apps")
    data object Cloud : PandoraRoute("cloud")
    data object Share : PandoraRoute("share")
    data object Remote : PandoraRoute("remote")
    data object Trash : PandoraRoute("trash")
    data object Favorites : PandoraRoute("favorites")
    data object Settings : PandoraRoute("settings")
    data object ImageViewer : PandoraRoute("image/{path}")
    data object VideoPlayer : PandoraRoute("videoPlayer/{path}")
    data object MusicPlayer : PandoraRoute("musicPlayer/{path}")
    data object ComicReader : PandoraRoute("comicReader/{path}")
}
