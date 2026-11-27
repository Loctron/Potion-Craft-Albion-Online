package com.example.potioncalc.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.potioncalc.R
import com.example.potioncalc.ui.theme.Cream
import com.example.potioncalc.ui.theme.LineDark

@Composable
fun SearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier, dark: Boolean = false) {
    val colors = if (dark) {
        OutlinedTextFieldDefaults.colors(
            focusedTextColor = Cream, unfocusedTextColor = Cream, cursorColor = Cream,
            focusedBorderColor = Cream, unfocusedBorderColor = LineDark,
            focusedLeadingIconColor = Cream, unfocusedLeadingIconColor = Cream,
            focusedTrailingIconColor = Cream, unfocusedTrailingIconColor = Cream,
            focusedPlaceholderColor = Cream.copy(alpha = 0.6f), unfocusedPlaceholderColor = Cream.copy(alpha = 0.6f),
        )
    } else OutlinedTextFieldDefaults.colors()
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.search_by_name)) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear_search))
                }
            }
        },
        singleLine = true,
        colors = colors,
        modifier = modifier.fillMaxWidth(),
    )
}
