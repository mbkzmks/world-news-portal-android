package jp.aipopcorn.worldnewsportal

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.os.Bundle
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import jp.aipopcorn.worldnewsportal.ui.feed.NewsDisplayMode
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedRoute
import jp.aipopcorn.worldnewsportal.ui.feed.NewsFeedViewModel
import jp.aipopcorn.worldnewsportal.ui.settings.SettingsRoute
import jp.aipopcorn.worldnewsportal.ui.theme.AppTab
import jp.aipopcorn.worldnewsportal.ui.theme.WorldNewsPortalTheme
import kotlinx.serialization.Serializable
import org.koin.androidx.viewmodel.ext.android.viewModel

@Serializable
data object NewsFeedDestination

@Serializable
data object BookmarksDestination

@Serializable
data object SettingsDestination

class MainActivity : ComponentActivity() {

    private val newsFeedViewModel: NewsFeedViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Must be called strictly before super.onCreate() per Android SplashScreen API rules.
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        splashScreen.setKeepOnScreenCondition {
            !newsFeedViewModel.isInitialLocalCheckComplete.value
        }

        splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
            val splashView = splashScreenViewProvider.view
            val iconView = runCatching { splashScreenViewProvider.iconView }.getOrNull()

            val fadeOut = ObjectAnimator.ofFloat(splashView, View.ALPHA, 1f, 0f)
            val animators = buildList {
                add(fadeOut)
                if (iconView != null) {
                    add(ObjectAnimator.ofFloat(iconView, View.SCALE_X, 1f, 1.08f))
                    add(ObjectAnimator.ofFloat(iconView, View.SCALE_Y, 1f, 1.08f))
                }
            }

            AnimatorSet().apply {
                duration = SPLASH_EXIT_DURATION_MS
                interpolator = DecelerateInterpolator()
                playTogether(animators)
                doOnEnd { splashScreenViewProvider.remove() }
                start()
            }
        }

        enableEdgeToEdge()
        setContent {
            WorldNewsPortalTheme {
                val navController = rememberNavController()
                val navigateToTab: (AppTab) -> Unit = { tab ->
                    val destination: Any = when (tab) {
                        AppTab.NEWS -> NewsFeedDestination
                        AppTab.BOOKMARKS -> BookmarksDestination
                        AppTab.SETTINGS -> SettingsDestination
                    }
                    navController.navigate(destination) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = NewsFeedDestination,
                ) {
                    composable<NewsFeedDestination> {
                        NewsFeedRoute(
                            displayMode = NewsDisplayMode.ALL,
                            onTabSelected = navigateToTab,
                            viewModel = newsFeedViewModel,
                        )
                    }
                    composable<BookmarksDestination> {
                        NewsFeedRoute(
                            displayMode = NewsDisplayMode.BOOKMARKS,
                            onTabSelected = navigateToTab,
                            viewModel = newsFeedViewModel,
                        )
                    }
                    composable<SettingsDestination> {
                        SettingsRoute(
                            onTabSelected = navigateToTab,
                        )
                    }
                }
            }
        }
    }

    companion object {
        private const val SPLASH_EXIT_DURATION_MS = 260L
    }
}
