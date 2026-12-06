package be.vives.optijd.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import be.vives.optijd.R
import be.vives.optijd.domain.model.Station
import be.vives.optijd.ui.theme.OpTijdTheme

/**
 * A Station field: a search text field with, while [expanded], a scrollable list of matching
 * [suggestions] from the local Station table. Picking one calls [onSelect]. The "×" button
 * clears the text.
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
    Column(modifier = modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text(label) },
            placeholder = { Text(stringResource(R.string.station_search_placeholder)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_clear_text))
                    }
                }
            } else {
                null
            },
            isError = errorText != null,
            supportingText = errorText?.let { { Text(it) } },
            enabled = enabled,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (expanded && query.isNotBlank()) {
            if (suggestions.isEmpty()) {
                Text(
                    text = stringResource(R.string.station_no_results),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                // A bounded height, so this LazyColumn can sit inside the scrolling editor form.
                LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                    items(suggestions, key = { it.id }) { station ->
                        ListItem(
                            headlineContent = { Text(station.name) },
                            leadingContent = { Icon(Icons.Rounded.Place, contentDescription = null) },
                            modifier = Modifier.clickable { onSelect(station) },
                        )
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
