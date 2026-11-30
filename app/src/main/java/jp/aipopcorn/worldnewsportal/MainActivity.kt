package jp.aipopcorn.worldnewsportal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedRoute
import jp.aipopcorn.worldnewsportal.ui.settings.SettingsRoute
import jp.aipopcorn.worldnewsportal.ui.theme.WorldNewsPortalTheme
import kotlinx.serialization.Serializable

@Serializable
data object NewsFeedDestination

@Serializable
data object SettingsDestination

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WorldNewsPortalTheme {
                val navController = rememberNavController()
                NavHost(
                    navController = navController,
                    startDestination = NewsFeedDestination,
                ) {
                    composable<NewsFeedDestination> {
                        NewsFeedRoute(
                            onSettingsClick = {
                                navController.navigate(SettingsDestination) {
                                    launchSingleTop = true
                                }
                            },
                        )
                    }
                    composable<SettingsDestination> {
                        SettingsRoute(
                            onNavigateBack = {
                                navController.popBackStack()
                            },
                        )
                    }
                }
            }
        }
    }
}
