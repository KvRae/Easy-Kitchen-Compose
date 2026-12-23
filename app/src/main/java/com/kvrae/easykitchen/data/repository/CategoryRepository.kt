package com.kvrae.easykitchen.data.repository

import com.kvrae.easykitchen.data.local.dao.CategoryDao
import com.kvrae.easykitchen.data.mapper.toEntity
import com.kvrae.easykitchen.data.mapper.toResponse
import com.kvrae.easykitchen.data.remote.datasource.CategoryRemoteDataSource
import com.kvrae.easykitchen.data.remote.dto.CategoryResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

interface CategoryRepository {
    /** Saved categories first (if any), then the server's. See [cacheThenNetwork]. */
    fun observeCategories(): Flow<Result<List<CategoryResponse>>>

    /** Saved categories when there are any, otherwise the server's. */
    suspend fun getCategories(): Result<List<CategoryResponse>> = observeCategories().first()
}

class CategoryRepositoryImpl(
    private val remoteDataSource: CategoryRemoteDataSource,
    private val categoryDao: CategoryDao
) : CategoryRepository {
    override fun observeCategories(): Flow<Result<List<CategoryResponse>>> = cacheThenNetwork(
        readCache = { categoryDao.getAll().map { it.toResponse() } },
        fetchAndSave = {
            remoteDataSource.getCategories().also { remote ->
                categoryDao.replaceAll(remote.map { it.toEntity() })
            }
        }
    )
}
