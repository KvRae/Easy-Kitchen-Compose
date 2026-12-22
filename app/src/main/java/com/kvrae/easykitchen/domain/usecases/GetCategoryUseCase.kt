package com.kvrae.easykitchen.domain.usecases

import com.kvrae.easykitchen.data.remote.dto.CategoryResponse
import com.kvrae.easykitchen.data.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow

class GetCategoryUseCase(
    private val repository: CategoryRepository
) {
    suspend operator fun invoke(): Result<List<CategoryResponse>> = repository.getCategories()

    /** Saved data at once, then the server's when it arrives. */
    fun observe(): Flow<Result<List<CategoryResponse>>> = repository.observeCategories()
}
