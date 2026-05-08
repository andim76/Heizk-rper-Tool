package de.andim76.heizkortool.data

import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface HeizkoerperDao {

    @Query("SELECT * FROM heizkoerper ORDER BY geschoss, raum, erstelltAm")
    fun getAll(): LiveData<List<Heizkoerper>>

    @Query("SELECT * FROM heizkoerper ORDER BY geschoss, raum, erstelltAm")
    suspend fun getAllSync(): List<Heizkoerper>

    @Query("SELECT * FROM heizkoerper WHERE id = :id")
    suspend fun getById(id: Long): Heizkoerper?

    @Insert
    suspend fun insert(heizkoerper: Heizkoerper): Long

    @Update
    suspend fun update(heizkoerper: Heizkoerper)

    @Delete
    suspend fun delete(heizkoerper: Heizkoerper)
}
