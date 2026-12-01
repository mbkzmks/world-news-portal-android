package jp.aipopcorn.worldnewsportal.ui.theme

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import jp.aipopcorn.worldnewsportal.R

private val TeardropShape: Shape = RoundedCornerShape(
    topStartPercent = 50,
    topEndPercent = 50,
    bottomStartPercent = 50,
    bottomEndPercent = 12,
)

@Composable
private fun MaskedAdaptiveIconSample(
    label: String,
    maskShape: Shape,
    showSafeZoneGuide: Boolean = false,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Android Adaptive Icon masks crop the central 72dp out of the 108dp canvas.
        // Here we render at 108dp scale inside a 72dp clipped viewport to simulate real launchers.
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(maskShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_background),
                contentDescription = null,
                modifier = Modifier.size(108.dp),
            )
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                contentDescription = label,
                modifier = Modifier.size(108.dp),
            )
            if (showSafeZoneGuide) {
                Canvas(modifier = Modifier.size(66.dp)) {
                    drawCircle(
                        color = Color(0x99E77339),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MonochromeIconSample() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_monochrome),
                contentDescription = "Monochrome",
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onPrimaryContainer),
                modifier = Modifier.size(108.dp),
            )
        }
        Text(
            text = "Monochrome",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(name = "Adaptive Icon Masks & Safe Zone", showBackground = true)
@Composable
private fun AdaptiveIconMasksPreview() {
    WorldNewsPortalTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    MaskedAdaptiveIconSample(
                        label = "Circle",
                        maskShape = CircleShape,
                    )
                    MaskedAdaptiveIconSample(
                        label = "Rounded Sq",
                        maskShape = RoundedCornerShape(18.dp),
                    )
                    MaskedAdaptiveIconSample(
                        label = "Teardrop",
                        maskShape = TeardropShape,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    MaskedAdaptiveIconSample(
                        label = "66dp Safe",
                        maskShape = CircleShape,
                        showSafeZoneGuide = true,
                    )
                    MonochromeIconSample()
                }
            }
        }
    }
}

@Preview(name = "Splash Screen - Light", showBackground = true, widthDp = 320, heightDp = 520)
@Composable
private fun SplashScreenLightPreview() {
    WorldNewsPortalTheme(darkTheme = false) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PopcornPaper),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_splash_icon),
                contentDescription = "Splash Icon",
                modifier = Modifier.size(288.dp),
            )
        }
    }
}

@Preview(
    name = "Splash Screen - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    widthDp = 320,
    heightDp = 520,
)
@Composable
private fun SplashScreenDarkPreview() {
    WorldNewsPortalTheme(darkTheme = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SurfaceDark),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_splash_icon),
                contentDescription = "Splash Icon Dark",
                modifier = Modifier.size(288.dp),
            )
        }
    }
}
