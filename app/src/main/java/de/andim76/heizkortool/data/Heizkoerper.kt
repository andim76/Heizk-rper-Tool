package de.andim76.heizkortool.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "heizkoerper")
data class Heizkoerper(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bildPfad: String? = null,
    val geschoss: String = "",
    val raum: String = "",
    val breite: Int = 0,
    val hoehe: Int = 0,
    val tiefe: Int = 0,
    val typ: String = "",
    val ventilTyp: String = "",
    val ventilDn: String = "",
    val notizen: String = "",
    val erstelltAm: Long = System.currentTimeMillis()
)
