package com.example.foodomer

import android.content.Context
import androidx.room.withTransaction
import com.example.foodomer.database.AppDatabase
import com.example.foodomer.database.repositories.CategoryRepository
import com.example.foodomer.database.repositories.FoodRepository
import com.example.foodomer.database.repositories.HistoryRepository
import com.example.foodomer.nfc.NfcShareManager
import com.example.foodomer.share.ImportFoodUseCase

interface IAppContainer {
    val foodRepository: FoodRepository
    val categoryRepository: CategoryRepository
    val historyRepository: HistoryRepository
    val importFoodUseCase: ImportFoodUseCase
    val nfcShareManager: NfcShareManager
    val runInTransaction: suspend (suspend () -> Unit) -> Unit
}

class AppContainer(context: Context) : IAppContainer {
    private val appDB = AppDatabase.getInstance(context)
    override val runInTransaction: suspend (suspend () -> Unit) -> Unit = { block ->
        appDB.withTransaction { block() }
    }
    override val foodRepository by lazy {
        FoodRepository(appDB.foodDAO())
    }
    override val categoryRepository by lazy {
        CategoryRepository(appDB.categoryDAO())
    }
    override val historyRepository by lazy {
        HistoryRepository(appDB.historyDAO())
    }
    override val importFoodUseCase by lazy {
        ImportFoodUseCase(
            foodRepository = foodRepository,
            categoryRepository = categoryRepository,
            runInTransaction = { block -> appDB.withTransaction { block() } }
        )
    }
    override val nfcShareManager by lazy {
        NfcShareManager()
    }
}
