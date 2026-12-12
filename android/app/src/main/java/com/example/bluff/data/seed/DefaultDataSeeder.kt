package com.example.bluff.data.seed

import com.example.bluff.data.repository.CategoryRepository

class DefaultDataSeeder(
    private val categoryRepository: CategoryRepository
) {
    suspend fun seedIfNeeded() {
        categoryRepository.seedDefaultCategoriesIfNeeded()
    }
}
