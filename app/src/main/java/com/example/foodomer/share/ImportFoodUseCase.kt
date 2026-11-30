package com.example.foodomer.share

import com.example.foodomer.database.entities.Category
import com.example.foodomer.database.entities.Food
import com.example.foodomer.database.repositories.CategoryRepository
import com.example.foodomer.database.repositories.FoodRepository

data class ImportFoodResult(
    val foodId: Long,
    val foodName: String,
    val categoryName: String,
    val createdNewCategory: Boolean
)

class ImportFoodUseCase(
    private val foodRepository: FoodRepository,
    private val categoryRepository: CategoryRepository,
    private val runInTransaction: suspend (suspend () -> ImportFoodResult) -> ImportFoodResult = { block -> block() }
) {
    suspend operator fun invoke(payload: FoodSharePayload): ImportFoodResult = runInTransaction {
        val cleanCategoryName = payload.categoryName.trim()
        val existingCategory = categoryRepository.findByNameIgnoreCase(cleanCategoryName)

        val resolvedCategoryId: Int
        val resolvedCategoryName: String
        val createdNewCategory: Boolean

        if (existingCategory != null) {
            resolvedCategoryId = existingCategory.id
            resolvedCategoryName = existingCategory.name
            createdNewCategory = false
        } else {
            val newId = categoryRepository.insertAndReturnId(
                Category(
                    name = cleanCategoryName,
                    description = "Imported category"
                )
            )
            resolvedCategoryId = newId.toInt()
            resolvedCategoryName = cleanCategoryName
            createdNewCategory = true
        }

        val preservedFoodName = payload.name.trim()
        val newFoodId = foodRepository.insertAndReturnId(
            Food(
                categoryId = resolvedCategoryId,
                name = preservedFoodName,
                price = payload.price,
                img = "",
                description = payload.description.trim(),
                restaurantName = payload.restaurantName.trim(),
                address = payload.address.trim(),
                latitude = payload.latitude,
                longitude = payload.longitude,
                mealTypes = payload.mealTypes
            )
        )

        ImportFoodResult(
            foodId = newFoodId,
            foodName = preservedFoodName,
            categoryName = resolvedCategoryName,
            createdNewCategory = createdNewCategory
        )
    }
}
