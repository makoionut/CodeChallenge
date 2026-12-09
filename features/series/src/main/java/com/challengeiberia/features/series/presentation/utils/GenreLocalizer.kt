package com.challengeiberia.features.series.presentation.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.challengeiberia.features.series.R

/**
 * Maps raw API strings for genres and statuses to localized string resources.
 */
@Suppress("CyclomaticComplexMethod")
@Composable
fun localizeGenre(genre: String): String = when (genre.lowercase().trim()) {
    "action" -> stringResource(R.string.genre_action)
    "adventure" -> stringResource(R.string.genre_adventure)
    "anime" -> stringResource(R.string.genre_anime)
    "children" -> stringResource(R.string.genre_children)
    "comedy" -> stringResource(R.string.genre_comedy)
    "crime" -> stringResource(R.string.genre_crime)
    "drama" -> stringResource(R.string.genre_drama)
    "family" -> stringResource(R.string.genre_family)
    "fantasy" -> stringResource(R.string.genre_fantasy)
    "history" -> stringResource(R.string.genre_history)
    "horror" -> stringResource(R.string.genre_horror)
    "legal" -> stringResource(R.string.genre_legal)
    "medical" -> stringResource(R.string.genre_medical)
    "music" -> stringResource(R.string.genre_music)
    "mystery" -> stringResource(R.string.genre_mystery)
    "romance" -> stringResource(R.string.genre_romance)
    "science-fiction", "sci-fi", "science fiction" -> stringResource(R.string.genre_science_fiction)
    "sports" -> stringResource(R.string.genre_sports)
    "supernatural" -> stringResource(R.string.genre_supernatural)
    "thriller" -> stringResource(R.string.genre_thriller)
    "war" -> stringResource(R.string.genre_war)
    "western" -> stringResource(R.string.genre_western)
    else -> genre
}

@Composable
fun localizeStatus(status: String): String = when (status.lowercase().trim()) {
    "running" -> stringResource(R.string.status_running)
    "ended" -> stringResource(R.string.status_ended)
    "to be determined", "tbd" -> stringResource(R.string.status_to_be_determined)
    "in development" -> stringResource(R.string.status_in_development)
    else -> status
}
