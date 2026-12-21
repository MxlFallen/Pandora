package com.pandora.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.pandora.app.modules.home.HomeScreen
import com.pandora.app.modules.apps.AppsScreen
import com.pandora.app.modules.archives.ArchivesScreen
import com.pandora.app.modules.converter.ConverterScreen
import com.pandora.app.modules.explorer.ExplorerScreen
import com.pandora.app.modules.explorer.SafExplorerScreen
import com.pandora.app.engine.FileCategory
import com.pandora.app.modules.library.ComicReaderScreen
import com.pandora.app.modules.library.FavoritesScreen
import com.pandora.app.modules.library.SettingsScreen
import com.pandora.app.modules.library.TrashScreen
import com.pandora.app.modules.images.ImageViewerScreen
import com.pandora.app.modules.music.MusicPlayerScreen
import com.pandora.app.modules.network.CloudScreen
import com.pandora.app.modules.network.RemoteScreen
import com.pandora.app.modules.network.ShareScreen
import com.pandora.app.modules.shared.MediaBrowserScreen
import com.pandora.app.modules.video.VideoPlayerScreen
import java.io.File

@Composable
fun PandoraNavHost(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = PandoraRoute.Home.route
    ) {
        composable(PandoraRoute.Home.route) {
            HomeScreen(navController = navController)
        }
        composable(PandoraRoute.Explorer.route) {
            ExplorerScreen(navController = navController, path = null)
        }
        composable("explorer/{path}") { backStackEntry ->
            val encodedPath = backStackEntry.arguments?.getString("path") ?: ""
            val path = RouteArgs.decode(encodedPath)
            ExplorerScreen(navController = navController, path = path)
        }
        composable(PandoraRoute.ImageViewer.route) { backStackEntry ->
            val path = RouteArgs.decode(backStackEntry.arguments?.getString("path") ?: "")
            ImageViewerScreen(file = File(path), navController = navController)
        }
        composable(PandoraRoute.VideoPlayer.route) { backStackEntry ->
            val path = RouteArgs.decode(backStackEntry.arguments?.getString("path") ?: "")
            VideoPlayerScreen(file = File(path), navController = navController)
        }
        composable(PandoraRoute.MusicPlayer.route) { backStackEntry ->
            val path = RouteArgs.decode(backStackEntry.arguments?.getString("path") ?: "")
            MusicPlayerScreen(file = File(path), navController = navController)
        }
        composable(PandoraRoute.ComicReader.route) { backStackEntry ->
            val path = RouteArgs.decode(backStackEntry.arguments?.getString("path") ?: "")
            ComicReaderScreen(file = File(path), navController = navController)
        }
        composable(PandoraRoute.SafExplorer.route) { backStackEntry ->
            val uri = RouteArgs.decode(backStackEntry.arguments?.getString("uri") ?: "")
            SafExplorerScreen(rootUri = uri, navController = navController)
        }
        composable(PandoraRoute.Gallery.route) {
            MediaBrowserScreen(
                title = "Galeria",
                navController = navController,
                categories = setOf(FileCategory.IMAGE, FileCategory.VIDEO),
                showThumbnails = true
            )
        }
        composable(PandoraRoute.Library.route) {
            MediaBrowserScreen(
                title = "Biblioteca",
                navController = navController,
                categories = setOf(FileCategory.DOCUMENT, FileCategory.BOOK, FileCategory.COMIC, FileCategory.TEXT)
            )
        }
        composable(PandoraRoute.Music.route) {
            MediaBrowserScreen(
                title = "Música",
                navController = navController,
                categories = setOf(FileCategory.AUDIO)
            )
        }
        composable(PandoraRoute.Images.route) {
            MediaBrowserScreen(
                title = "Imagens",
                navController = navController,
                categories = setOf(FileCategory.IMAGE),
                showThumbnails = true
            )
        }
        composable(PandoraRoute.Video.route) {
            MediaBrowserScreen(
                title = "Vídeo",
                navController = navController,
                categories = setOf(FileCategory.VIDEO)
            )
        }
        composable(PandoraRoute.Converter.route) {
            ConverterScreen(navController = navController)
        }
        composable(PandoraRoute.Archives.route) {
            ArchivesScreen(navController = navController)
        }
        composable(PandoraRoute.Apps.route) {
            AppsScreen(navController = navController)
        }
        composable(PandoraRoute.Cloud.route) {
            CloudScreen(navController = navController)
        }
        composable(PandoraRoute.Share.route) {
            ShareScreen(navController = navController)
        }
        composable(PandoraRoute.Remote.route) {
            RemoteScreen(navController = navController)
        }
        composable(PandoraRoute.Trash.route) {
            TrashScreen(navController = navController)
        }
        composable(PandoraRoute.Favorites.route) {
            FavoritesScreen(navController = navController)
        }
        composable(PandoraRoute.Settings.route) {
            SettingsScreen(navController = navController)
        }
    }
}
