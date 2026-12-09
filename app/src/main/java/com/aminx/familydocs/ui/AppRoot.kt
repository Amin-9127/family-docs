package com.aminx.familydocs.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aminx.familydocs.MainActivity
import com.aminx.familydocs.data.Vault
import com.aminx.familydocs.ui.screens.DocFormScreen
import com.aminx.familydocs.ui.screens.DocScreen
import com.aminx.familydocs.ui.screens.LockScreen
import com.aminx.familydocs.ui.screens.MainScreen
import com.aminx.familydocs.ui.screens.PersonScreen
import com.aminx.familydocs.ui.screens.QuickShowScreen
import com.aminx.familydocs.ui.screens.SecurityScreen
import com.aminx.familydocs.ui.screens.SetupScreen
import com.aminx.familydocs.ui.screens.TypesScreen
import com.aminx.familydocs.ui.theme.LocalFd

object Routes {
    const val MAIN = "main"
    fun person(id: String) = "person/$id"
    fun doc(id: String) = "doc/$id"
    fun show(id: String) = "show/$id"
    fun form(docId: String? = null, personId: String? = null, renewOf: String? = null, manual: Boolean = false, type: String? = null): String =
        "form?docId=${docId ?: ""}&personId=${personId ?: ""}&renewOf=${renewOf ?: ""}&manual=${if (manual) "1" else ""}&type=${type ?: ""}"
    const val SECURITY = "security"
    const val TYPES = "types"
}

@Composable
fun AppRoot(vm: AppViewModel) {
    val fd = LocalFd.current
    val view = LocalView.current
    val activity = LocalContext.current.findActivity()
    val dark = vm.prefs.darkMode
    SideEffect {
        val c = WindowCompat.getInsetsController(activity.window, view)
        c.isAppearanceLightStatusBars = !dark
        c.isAppearanceLightNavigationBars = !dark
    }
    val hide = vm.prefs.hideRecents
    LaunchedEffect(hide) { (activity as? MainActivity)?.applySecure(hide) }

    val loaded by Vault.loaded.collectAsState()
    when {
        !vm.prefs.onboarded -> SetupScreen(vm)
        vm.locked -> LockScreen(vm)
        !loaded -> Box(Modifier.fillMaxSize().background(fd.bg), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        else -> AppNav(vm)
    }
}

@Composable
private fun AppNav(vm: AppViewModel) {
    val nav = rememberNavController()
    val data by Vault.data.collectAsState()
    NavHost(navController = nav, startDestination = Routes.MAIN) {
        composable(Routes.MAIN) { MainScreen(vm, data, nav) }
        composable("person/{id}") { e -> PersonScreen(vm, data, nav, e.arguments?.getString("id") ?: "") }
        composable("doc/{id}") { e -> DocScreen(vm, data, nav, e.arguments?.getString("id") ?: "") }
        composable("show/{id}") { e -> QuickShowScreen(data, e.arguments?.getString("id") ?: "") { nav.popBackStack() } }
        composable(
            "form?docId={docId}&personId={personId}&renewOf={renewOf}&manual={manual}&type={type}",
            arguments = listOf(
                navArgument("docId") { type = NavType.StringType; defaultValue = "" },
                navArgument("personId") { type = NavType.StringType; defaultValue = "" },
                navArgument("renewOf") { type = NavType.StringType; defaultValue = "" },
                navArgument("manual") { type = NavType.StringType; defaultValue = "" },
                navArgument("type") { type = NavType.StringType; defaultValue = "" }
            )
        ) { e ->
            val a = e.arguments
            DocFormScreen(
                vm, data, nav,
                docId = a?.getString("docId")?.takeIf { it.isNotBlank() },
                presetPerson = a?.getString("personId")?.takeIf { it.isNotBlank() },
                renewOf = a?.getString("renewOf")?.takeIf { it.isNotBlank() },
                manual = a?.getString("manual") == "1",
                presetType = a?.getString("type")?.takeIf { it.isNotBlank() }
            )
        }
        composable(Routes.SECURITY) { SecurityScreen(vm) { nav.popBackStack() } }
        composable(Routes.TYPES) { TypesScreen(vm, data) { nav.popBackStack() } }
    }
}
