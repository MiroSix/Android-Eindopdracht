package be.vives.optijd.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import be.vives.optijd.R
import be.vives.optijd.domain.model.Station
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * A Station field: a search text field with, while [expanded], a scrollable list of matching
 * [suggestions] from the local Station table. Picking one calls [onSelect].
 */
@Composable
fun StationPicker(
    label: String,
    query: String,
    onQueryChange: (String) -> Unit,
    suggestions: List<Station>,
    expanded: Boolean,
    onSelect: (Station) -> Unit,
    modifier: Modifier = Modifier,
    errorText: String? = null,
    enabled: Boolean = true,
) {
    val dimens = OpTijdTheme.dimens
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(dimens.spacingSm)) {
        OpTijdTextField(
            value = query,
            onValueChange = onQueryChange,
            label = label,
            modifier = Modifier.fillMaxWidth(),
            placeholder = stringResource(R.string.station_search_placeholder),
            leadingIcon = Icons.Rounded.Search,
            clearable = true,
            errorText = errorText,
            enabled = enabled,
        )
        if (expanded && query.isNotBlank()) {
            if (suggestions.isEmpty()) {
                Text(
                    text = stringResource(R.string.station_no_results),
                    style = OpTijdTheme.typography.caption,
                    color = OpTijdTheme.colors.textSecondary,
                )
            } else {
                // A bounded height, so this LazyColumn can sit inside the scrolling editor form.
                LazyColumn(
                    modifier = Modifier.heightIn(max = dimens.suggestionsMaxHeight),
                    verticalArrangement = Arrangement.spacedBy(dimens.spacingSm),
                ) {
                    items(suggestions, key = { it.id }) { station ->
                        ListRow(title = station.name, onClick = { onSelect(station) }, leadingIcon = Icons.Rounded.Place)
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StationPickerPreview() {
    OpTijdTheme {
        StationPicker(
            label = "Van",
            query = "Gent",
            onQueryChange = {},
            suggestions = listOf(
                Station("1", "Gent-Dampoort", 0.0, 0.0),
                Station("2", "Gent-Sint-Pieters", 0.0, 0.0),
            ),
            expanded = true,
            onSelect = {},
        )
    }
}
