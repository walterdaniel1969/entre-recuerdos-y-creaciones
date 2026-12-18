package ar.recuerdos.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/*
 * El esquema es idéntico al de la v2.0 (misma tabla, columnas, clave foránea e índice),
 * así que la base "taller_v2.db" existente se abre sin migración y no se pierde nada.
 */

@Entity
data class Perfil(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val nombre: String,
    val intereses: String = "",
    val apoyo: String = "",
    val nivel: Int = 1,
)

@Entity(
    foreignKeys = [ForeignKey(
        entity = Perfil::class,
        parentColumns = ["id"],
        childColumns = ["perfil"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("perfil")],
)
data class Registro(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val perfil: String,
    val actividad: String,
    val fecha: Long = System.currentTimeMillis(),
    val estado: String,
    val nota: String = "",
)

/** Estados de observación que registra el coordinador. */
object Estados {
    const val PARTICIPANTE = "Realizada por participante"
    const val AUTONOMIA = "Con autonomía"
    const val ACOMPANAMIENTO = "Con acompañamiento"
    const val ADAPTACION = "Requiere adaptación"
    const val NO_OBSERVADO = "No observado"
    val observables = listOf(AUTONOMIA, ACOMPANAMIENTO, ADAPTACION, NO_OBSERVADO)
}

@Dao
interface RecuerdosDao {
    @Query("SELECT * FROM Perfil ORDER BY nombre COLLATE NOCASE")
    fun perfiles(): Flow<List<Perfil>>

    @Query("SELECT * FROM Registro ORDER BY fecha DESC")
    fun registros(): Flow<List<Registro>>

    @Query("SELECT * FROM Perfil")
    suspend fun allProfiles(): List<Perfil>

    @Query("SELECT * FROM Registro")
    suspend fun allRecords(): List<Registro>

    @Upsert suspend fun guardar(perfil: Perfil)
    @Upsert suspend fun guardar(registro: Registro)
    @Upsert suspend fun guardarPerfiles(perfiles: List<Perfil>)
    @Upsert suspend fun guardarRegistros(registros: List<Registro>)
    @Delete suspend fun borrar(perfil: Perfil)
    @Delete suspend fun borrar(registro: Registro)

    @Query("DELETE FROM Perfil") suspend fun clearProfiles()
    @Query("DELETE FROM Registro") suspend fun clearRecords()
}

@Database(entities = [Perfil::class, Registro::class], version = 1, exportSchema = true)
abstract class Base : RoomDatabase() {
    abstract fun dao(): RecuerdosDao

    companion object {
        @Volatile private var instance: Base? = null
        fun get(context: Context): Base = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, Base::class.java, "taller_v2.db")
                .build().also { instance = it }
        }
    }
}
