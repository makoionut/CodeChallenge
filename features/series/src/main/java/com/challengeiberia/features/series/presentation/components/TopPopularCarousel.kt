package com.challengeiberia.features.series.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.challengeiberia.features.series.R
import com.challengeiberia.features.series.domain.model.Series
import com.challengeiberia.features.series.presentation.utils.localizeGenre

/**
 * Horizontally scrolling carousel with the top 7 popular shows (REQ-02).
 */
@Composable
fun TopPopularCarousel(
    shows: List<Series>,
    onFavoriteToggled: (Series) -> Unit,
    modifier: Modifier = Modifier,
    onShowClick: (Long) -> Unit = {},
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items = shows, key = { it.id }) { show ->
            TopPopularCard(
                show = show,
                onFavoriteToggled = onFavoriteToggled,
                onShowClick = onShowClick,
            )
        }
    }
}

/**
 * Hero-style card: poster background, favorite toggle top-right, details
 * overlay bottom-left (REQ-03).
 */
@Composable
private fun TopPopularCard(
    show: Series,
    onFavoriteToggled: (Series) -> Unit,
    onShowClick: (Long) -> Unit,
) {
    Box(
        modifier = Modifier
            .height(220.dp)
            .width(160.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onShowClick(show.id) },
    ) {
        AsyncImage(
            model = show.posterUrl,
            contentDescription = show.name,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        // Gradient scrim for text legibility.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)),
                    ),
                ),
        )
        // Favorite toggle — top-right.
        IconButton(
            onClick = { onFavoriteToggled(show) },
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
            Icon(
                imageVector = if (show.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentDescription = stringResource(R.string.series_favorite_accessibility, show.name),
                tint = if (show.isFavorite) MaterialTheme.colorScheme.primary else Color.White,
            )
        }
        // Details — bottom-left.
        TopPopularCardDetails(show = show, modifier = Modifier.align(Alignment.BottomStart))
    }
}

/**
 * Details overlay (genre · year · rating) at the bottom-left of the card.
 */
@Composable
private fun TopPopularCardDetails(
    show: Series,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(10.dp)) {
        Text(
            text = show.genres.firstOrNull()?.let { localizeGenre(it) }.orEmpty(),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
        )
        Text(
            text = show.premieredYear?.toString().orEmpty(),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.Star,
                contentDescription = stringResource(
                    R.string.series_rating_accessibility,
                    show.rating?.toString().orEmpty(),
                ),
                tint = Color.White,
                modifier = Modifier.height(14.dp),
            )
            Text(
                text = show.rating?.toString().orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
            )
        }
    }
}
