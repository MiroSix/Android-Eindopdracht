package be.vives.optijd

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * Single activity that hosts the Compose UI.
 * The screens and navigation are added in a later step (spec 04).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Edge-to-edge; the default system bar style follows the system dark mode, which is also
        // what OpTijdTheme follows, so the status bar icons are dark in the light theme.
        enableEdgeToEdge()
        setContent {
            OpTijdTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = OpTijdTheme.colors.background) {}
            }
        }
    }
}
