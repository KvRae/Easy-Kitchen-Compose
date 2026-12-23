package com.kvrae.easykitchen.data.repository

import com.kvrae.easykitchen.data.local.dao.IngredientDao
import com.kvrae.easykitchen.data.mapper.toEntity
import com.kvrae.easykitchen.data.mapper.toResponse
import com.kvrae.easykitchen.data.remote.datasource.IngredientRemoteDataSource
import com.kvrae.easykitchen.data.remote.dto.IngredientResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

interface IngredientRepository {
    /** Saved ingredients first (if any), then the server's. See [cacheThenNetwork]. */
    fun observeIngredients(): Flow<Result<List<IngredientResponse>>>

    /** Saved ingredients when there are any, otherwise the server's. */
    suspend fun getIngredients(): Result<List<IngredientResponse>> = observeIngredients().first()
}

class IngredientRepositoryImpl(
    private val remoteDataSource: IngredientRemoteDataSource,
    private val ingredientDao: IngredientDao
) : IngredientRepository {
    override fun observeIngredients(): Flow<Result<List<IngredientResponse>>> = cacheThenNetwork(
        readCache = { ingredientDao.getAll().map { it.toResponse() } },
        fetchAndSave = {
            remoteDataSource.getIngredients().also { remote ->
                ingredientDao.replaceAll(remote.map { it.toEntity() })
            }
        }
    )
}
