package com.challengeiberia.features.series.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.challengeiberia.features.series.R
import com.challengeiberia.features.series.presentation.utils.localizeGenre

/**
 * Quick filter chips: the "Favorites" toggle chip plus up to
 * [MAX_GENRE_CHIPS] genre chips (REQ-21, REQ-23). One genre can be combined
 * with the favorites filter (REQ-24).
 */
@Suppress("LongParameterList")
@Composable
fun SeriesFilterChips(
    availableGenres: List<String>,
    selectedGenre: String?,
    favoritesOnly: Boolean,
    onGenreSelected: (String?) -> Unit,
    onFavoritesToggled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(
                selected = favoritesOnly,
                onClick = onFavoritesToggled,
                label = { Text(stringResource(R.string.series_filter_favorites)) },
            )
        }
        items(availableGenres.take(MAX_GENRE_CHIPS)) { genre ->
            FilterChip(
                selected = selectedGenre == genre,
                onClick = { onGenreSelected(if (selectedGenre == genre) null else genre) },
                label = { Text(localizeGenre(genre)) },
            )
        }
    }
}

private const val MAX_GENRE_CHIPS = 7
