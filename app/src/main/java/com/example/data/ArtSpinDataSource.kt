package com.example.data

import com.example.model.ArtistWheel
import com.example.model.PracticeEntry
import com.example.model.WheelCategory
import com.example.model.WheelPalette
import kotlinx.coroutines.flow.Flow

interface ArtSpinDataSource {
    fun observeWheels(userId: String): Flow<List<ArtistWheel>>
    fun observePractices(userId: String): Flow<List<PracticeEntry>>
    suspend fun seedStarterWheels(userId: String): Result<Unit>
    suspend fun restoreStarterWheels(userId: String): Result<Unit>
    suspend fun createWheel(
        title: String,
        category: WheelCategory,
        words: List<String>,
        wordColors: List<String>,
        palette: WheelPalette
    ): Result<String>
    suspend fun updateWheel(
        wheelId: String,
        title: String,
        category: WheelCategory,
        words: List<String>,
        wordColors: List<String>,
        palette: WheelPalette
    ): Result<Unit>
    suspend fun incrementSpinCount(wheelId: String): Result<Unit>
    suspend fun deleteWheel(wheelId: String): Result<Unit>
    suspend fun logPractice(
        wheelId: String,
        wheelTitle: String,
        promptWord: String,
        durationMinutes: Long,
        completed: Boolean,
        note: String?
    ): Result<String>
    suspend fun updatePractice(
        practiceId: String,
        completed: Boolean,
        durationMinutes: Long,
        note: String?
    ): Result<Unit>
    suspend fun deletePractice(practiceId: String): Result<Unit>
}
