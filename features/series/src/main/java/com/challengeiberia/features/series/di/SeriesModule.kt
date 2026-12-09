package com.challengeiberia.features.series.di

import com.challengeiberia.features.series.data.cache.SearchResultCache
import com.challengeiberia.features.series.data.local.SeriesDatabase
import com.challengeiberia.features.series.data.remote.SeriesApiService
import com.challengeiberia.features.series.data.remote.SeriesNetworkFactory
import com.challengeiberia.features.series.data.repository.SeriesRepositoryImpl
import com.challengeiberia.features.series.domain.repository.SeriesRepository
import com.challengeiberia.features.series.domain.usecase.GetCatalogUseCase
import com.challengeiberia.features.series.domain.usecase.GetSeriesCastUseCase
import com.challengeiberia.features.series.domain.usecase.GetSeriesDetailsUseCase
import com.challengeiberia.features.series.domain.usecase.GetTopPopularUseCase
import com.challengeiberia.features.series.domain.usecase.ObserveFavoritesUseCase
import com.challengeiberia.features.series.domain.usecase.SearchSeriesUseCase
import com.challengeiberia.features.series.domain.usecase.ToggleFavoriteUseCase
import com.challengeiberia.features.series.presentation.viewmodels.SeriesDetailsViewModel
import com.challengeiberia.features.series.presentation.viewmodels.SeriesViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * Koin DI module for the Series feature.
 */
val seriesModule = module {
    // Network
    single { SeriesNetworkFactory.createOkHttpClient() }
    single { SeriesNetworkFactory.createRetrofit(get()) }
    single<SeriesApiService> { SeriesNetworkFactory.createApiService(get()) }

    // Local
    single { SeriesDatabase.create(androidContext()) }
    single { get<SeriesDatabase>().seriesDao() }

    // Cache
    single { SearchResultCache() }

    // Repository
    single<SeriesRepository> {
        SeriesRepositoryImpl(
            apiService = get(),
            seriesDao = get(),
            searchCache = get(),
        )
    }

    // Use cases
    factoryOf(::GetCatalogUseCase)
    factoryOf(::GetTopPopularUseCase)
    factoryOf(::SearchSeriesUseCase)
    factoryOf(::ToggleFavoriteUseCase)
    factoryOf(::ObserveFavoritesUseCase)
    factoryOf(::GetSeriesDetailsUseCase)
    factoryOf(::GetSeriesCastUseCase)

    // ViewModel
    viewModelOf(::SeriesViewModel)
    viewModel { (seriesId: Long) ->
        SeriesDetailsViewModel(
            seriesId = seriesId,
            getSeriesDetailsUseCase = get(),
            getSeriesCastUseCase = get(),
        )
    }
}
