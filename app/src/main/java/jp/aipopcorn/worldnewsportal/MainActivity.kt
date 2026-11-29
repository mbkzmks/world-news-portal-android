package jp.aipopcorn.worldnewsportal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedRoute
import jp.aipopcorn.worldnewsportal.ui.theme.WorldNewsPortalTheme
import kotlinx.serialization.Serializable

@Serializable
data object NewsFeedDestination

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
                        NewsFeedRoute()
                    }
                }
            }
        }
    }
}
