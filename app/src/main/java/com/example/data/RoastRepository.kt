package com.example.data

import kotlinx.coroutines.flow.Flow

class RoastRepository(private val roastDao: RoastDao) {
    val allItems: Flow<List<RoastEntity>> = roastDao.getAllRoasts()

    suspend fun insert(roast: RoastEntity): Long = roastDao.insertRoast(roast)

    suspend fun deleteById(id: Int) = roastDao.deleteRoastById(id)

    suspend fun clearAll() = roastDao.clearAllRoasts()
}
