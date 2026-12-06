package be.vives.optijd.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * A validation or error message in the negative colour. It is a live region, so TalkBack
 * announces it as soon as it appears.
 */
@Composable
fun ErrorText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = OpTijdTheme.typography.label,
        color = OpTijdTheme.colors.negative,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Preview
@Composable
private fun ErrorTextPreview() {
    OpTijdTheme {
        ErrorText(text = "Vul een treinnummer in")
    }
}
