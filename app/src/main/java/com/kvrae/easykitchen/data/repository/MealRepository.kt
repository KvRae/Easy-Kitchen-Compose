package com.kvrae.easykitchen.data.repository

import com.kvrae.easykitchen.data.local.dao.MealDao
import com.kvrae.easykitchen.data.mapper.toEntity
import com.kvrae.easykitchen.data.mapper.toResponse
import com.kvrae.easykitchen.data.remote.datasource.MealRemoteDataSource
import com.kvrae.easykitchen.data.remote.dto.MealResponse
interface MealRepository {
    suspend fun getMeals(): Result<List<MealResponse>>
}
class MealRepositoryImpl(
    private val remoteDataSource: MealRemoteDataSource,
    private val localDataSource: MealDao,
    private val recipeInfo: RecipeInfoRepository
) : MealRepository {
    override suspend fun getMeals(): Result<List<MealResponse>> {
        return try {
            // 1. Try fetching from remote
            val remoteMeals = remoteDataSource.getMeals()
            // 2. Sync with local DB (atomic clear + insert)
            localDataSource.replaceAll(remoteMeals.map { it.toEntity() })
            recipeInfo.saveFromServer(remoteMeals)
            Result.success(remoteMeals)
        } catch (e: Exception) {
            // 3. Fallback to local DB on failure (offline mode)
            val localMeals = localDataSource.getAllMeals()
            if (localMeals.isNotEmpty()) {
                Result.success(localMeals.map { it.toResponse() })
            } else {
                Result.failure(e)
            }
        }
    }
}
