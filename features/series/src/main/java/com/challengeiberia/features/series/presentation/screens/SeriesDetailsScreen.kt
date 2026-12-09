package com.challengeiberia.features.series.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.challengeiberia.features.series.R
import com.challengeiberia.features.series.domain.model.CastMember
import com.challengeiberia.features.series.domain.model.SeriesDetails
import com.challengeiberia.features.series.presentation.contracts.SeriesDetailsUiEffect
import com.challengeiberia.features.series.presentation.contracts.SeriesDetailsUiEvent
import com.challengeiberia.features.series.presentation.contracts.SeriesDetailsUiState
import com.challengeiberia.features.series.presentation.utils.localizeGenre
import com.challengeiberia.features.series.presentation.utils.localizeStatus
import com.challengeiberia.features.series.presentation.viewmodels.SeriesDetailsViewModel

/**
 * Stateful Series Details screen: collects state, renders Scaffold with a
 * top app bar (title + back icon) and the content per state.
 */
@Composable
fun SeriesDetailsScreen(
    viewModel: SeriesDetailsViewModel,
    onBackClick: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessage = stringResource(R.string.series_details_error_network)
    val currentErrorMessage by rememberUpdatedState(errorMessage)

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SeriesDetailsUiEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(currentErrorMessage)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            SeriesDetailsTopBar(onBackClick = onBackClick)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        when {
            state.isLoading -> SeriesDetailsLoadingState(modifier = Modifier.padding(innerPadding))
            state.error != null && state.details == null -> SeriesDetailsErrorState(
                onRetryClick = { viewModel.onEvent(SeriesDetailsUiEvent.RetryRequested) },
                modifier = Modifier.padding(innerPadding),
            )
            else -> SeriesDetailsContent(
                state = state,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

/**
 * Top app bar: title "Series Details", icon-only back button on the left.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeriesDetailsTopBar(onBackClick: () -> Unit) {
    TopAppBar(
        title = {
            Text(text = stringResource(R.string.series_details_screen_title))
        },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.series_details_action_back),
                )
            }
        },
        // El inset de la barra de estado ya se aplica en el Scaffold raíz de
        // MainActivity; sin esto, la barra queda con doble padding superior.
        windowInsets = WindowInsets(0, 0, 0, 0),
    )
}

/**
 * Scrollable detail content: hero image with name overlay, info section and
 * the cast row (hidden while empty).
 */
@Composable
private fun SeriesDetailsContent(
    state: SeriesDetailsUiState,
    modifier: Modifier = Modifier,
) {
    val details = state.details ?: return

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "hero") {
            SeriesDetailsHero(details = details)
        }
        item(key = "info") {
            SeriesDetailsInfoSection(details = details)
        }
        if (state.cast.isNotEmpty()) {
            item(key = "cast_title") {
                Text(
                    text = stringResource(R.string.series_details_section_cast),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            item(key = "cast_row") {
                SeriesCastRow(cast = state.cast)
            }
        }
    }
}

/**
 * Full-width hero image (original size) with a gradient scrim and the show
 * name overlaid at the bottom.
 */
@Composable
private fun SeriesDetailsHero(details: SeriesDetails) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp),
    ) {
        AsyncImage(
            model = details.heroImageUrl,
            contentDescription = details.name,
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
        Text(
            text = details.name,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp),
        )
    }
}

/**
 * Key/value rows with the maximum show information available.
 */
@Composable
private fun SeriesDetailsInfoSection(details: SeriesDetails) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.series_details_section_info),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        details.summary?.let { summary ->
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        InfoRow(
            label = stringResource(R.string.series_details_status_label),
            value = details.status?.let { localizeStatus(it) },
        )
        InfoRow(
            label = stringResource(R.string.series_details_genres_label),
            value = details.genres.map { localizeGenre(it) }
                .joinToString(", ").takeIf { it.isNotEmpty() },
        )
        InfoRow(label = stringResource(R.string.series_details_premiere_label), value = details.premieredDate)
        InfoRow(label = stringResource(R.string.series_details_ended_label), value = details.endedDate)
        InfoRow(label = stringResource(R.string.series_details_rating_label), value = details.rating?.toString())
        InfoRow(label = stringResource(R.string.series_details_language_label), value = details.language)
        InfoRow(label = stringResource(R.string.series_details_type_label), value = details.type)
        InfoRow(label = stringResource(R.string.series_details_network_label), value = details.networkName)
        InfoRow(label = stringResource(R.string.series_details_schedule_label), value = details.scheduleSummary)
        InfoRow(
            label = stringResource(R.string.series_details_runtime_label),
            value = details.averageRuntimeMinutes?.let { stringResource(R.string.series_details_runtime_minutes, it) },
        )
        InfoRow(label = stringResource(R.string.series_details_official_site_label), value = details.officialSite)
    }
}

/**
 * Single label/value row; hidden when [value] is null.
 */
@Composable
private fun InfoRow(label: String, value: String?) {
    if (value == null) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(120.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Horizontally scrolling cast list: circular photo with the name below.
 */
@Composable
private fun SeriesCastRow(cast: List<CastMember>) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items = cast, key = { it.personId }) { member ->
            SeriesCastItem(member = member)
        }
    }
}

/**
 * Cast member: circular photo (Coil AsyncImage clipped to CircleShape) with
 * the character or person name below it.
 */
@Composable
private fun SeriesCastItem(member: CastMember) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.width(72.dp),
    ) {
        AsyncImage(
            model = member.imageUrl,
            contentDescription = member.personName,
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            contentScale = ContentScale.Crop,
        )
        Text(
            text = member.characterName ?: member.personName,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Loading state: centered progress indicator.
 */
@Composable
private fun SeriesDetailsLoadingState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

/**
 * Error state: message + retry button.
 */
@Composable
private fun SeriesDetailsErrorState(
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.series_details_error_network),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetryClick) {
            Text(text = stringResource(R.string.series_action_retry))
        }
    }
}
