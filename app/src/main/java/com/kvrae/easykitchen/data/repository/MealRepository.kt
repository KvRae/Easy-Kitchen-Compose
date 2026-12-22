package com.kvrae.easykitchen.data.repository

import com.kvrae.easykitchen.data.local.dao.MealDao
import com.kvrae.easykitchen.data.mapper.toEntity
import com.kvrae.easykitchen.data.mapper.toResponse
import com.kvrae.easykitchen.data.remote.datasource.MealRemoteDataSource
import com.kvrae.easykitchen.data.remote.dto.MealResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

interface MealRepository {
    /** Saved meals first (if any), then the server's. See [cacheThenNetwork]. */
    fun observeMeals(): Flow<Result<List<MealResponse>>>

    /** Saved meals when there are any, otherwise the server's. */
    suspend fun getMeals(): Result<List<MealResponse>> = observeMeals().first()
}

class MealRepositoryImpl(
    private val remoteDataSource: MealRemoteDataSource,
    private val localDataSource: MealDao,
    private val recipeInfo: RecipeInfoRepository
) : MealRepository {
    override fun observeMeals(): Flow<Result<List<MealResponse>>> = cacheThenNetwork(
        readCache = { localDataSource.getAllMeals().map { it.toResponse() } },
        fetchAndSave = {
            remoteDataSource.getMeals().also { remote ->
                localDataSource.replaceAll(remote.map { it.toEntity() })
                recipeInfo.saveFromServer(remote)
            }
        }
    )
}
