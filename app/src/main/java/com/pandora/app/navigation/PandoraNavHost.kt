package com.pandora.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.pandora.app.modules.home.HomeScreen
import com.pandora.app.modules.explorer.ExplorerScreen
import com.pandora.app.modules.shared.PlaceholderScreen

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
            val path = java.net.URLDecoder.decode(encodedPath, "UTF-8")
            ExplorerScreen(navController = navController, path = path)
        }
        composable(PandoraRoute.Gallery.route) {
            PlaceholderScreen(title = "Galeria", navController = navController)
        }
        composable(PandoraRoute.Library.route) {
            PlaceholderScreen(title = "Biblioteca", navController = navController)
        }
        composable(PandoraRoute.Music.route) {
            PlaceholderScreen(title = "Música", navController = navController)
        }
        composable(PandoraRoute.Images.route) {
            PlaceholderScreen(title = "Imagens", navController = navController)
        }
        composable(PandoraRoute.Video.route) {
            PlaceholderScreen(title = "Vídeo", navController = navController)
        }
        composable(PandoraRoute.Converter.route) {
            PlaceholderScreen(title = "Conversor", navController = navController)
        }
        composable(PandoraRoute.Archives.route) {
            PlaceholderScreen(title = "Compactados", navController = navController)
        }
        composable(PandoraRoute.Apps.route) {
            PlaceholderScreen(title = "Aplicativos", navController = navController)
        }
        composable(PandoraRoute.Cloud.route) {
            PlaceholderScreen(title = "Nuvem", navController = navController)
        }
        composable(PandoraRoute.Share.route) {
            PlaceholderScreen(title = "Compartilhamento", navController = navController)
        }
        composable(PandoraRoute.Remote.route) {
            PlaceholderScreen(title = "Acesso remoto", navController = navController)
        }
        composable(PandoraRoute.Trash.route) {
            PlaceholderScreen(title = "Lixeira", navController = navController)
        }
        composable(PandoraRoute.Favorites.route) {
            PlaceholderScreen(title = "Favoritos", navController = navController)
        }
        composable(PandoraRoute.Settings.route) {
            PlaceholderScreen(title = "Configurações", navController = navController)
        }
    }
}
