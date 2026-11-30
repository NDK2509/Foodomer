package com.example.foodomer.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.foodomer.MainApplication
import com.example.foodomer.ui.viewmodels.CreateCategoryViewModel
import com.example.foodomer.ui.viewmodels.CreateFoodViewModel
import com.example.foodomer.ui.viewmodels.FoodDetailsViewModel
import com.example.foodomer.ui.viewmodels.HomeViewModel
import com.example.foodomer.ui.viewmodels.MapViewModel
import com.example.foodomer.ui.viewmodels.RandomHistoryViewModel
import com.example.foodomer.ui.viewmodels.RandomizerViewModel
import com.example.foodomer.ui.viewmodels.SettingsViewModel
import com.example.foodomer.ui.viewmodels.ShareImportViewModel
import com.example.foodomer.ui.viewmodels.TournamentViewModel

object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            val container = getApplication().container
            HomeViewModel(
                container.foodRepository,
                container.categoryRepository,
                container.historyRepository
            )
        }

        initializer {
            val container = getApplication().container
            RandomizerViewModel(
                container.foodRepository,
                container.categoryRepository,
                container.historyRepository
            )
        }

        initializer {
            CreateCategoryViewModel(
                getApplication().container.categoryRepository
            )
        }

        initializer {
            val container = getApplication().container
            CreateFoodViewModel(
                container.foodRepository,
                container.categoryRepository
            )
        }

        initializer {
            FoodDetailsViewModel(
                getApplication().container.foodRepository
            )
        }

        initializer {
            val container = getApplication().container
            RandomHistoryViewModel(
                container.historyRepository,
                container.categoryRepository
            )
        }

        initializer {
            ShareImportViewModel(
                getApplication().container.importFoodUseCase
            )
        }

        initializer {
            val container = getApplication().container
            MapViewModel(
                container.foodRepository,
                container.categoryRepository
            )
        }

        initializer {
            val container = getApplication().container
            TournamentViewModel(
                container.foodRepository,
                container.categoryRepository,
                container.historyRepository
            )
        }

        initializer {
            val container = getApplication().container
            SettingsViewModel(
                container.categoryRepository,
                container.foodRepository,
                container.historyRepository,
                container.runInTransaction
            )
        }
    }
}

fun CreationExtras.getApplication(): MainApplication =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MainApplication)
