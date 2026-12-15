package app.teajudo.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import app.teajudo.data.remote.json
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Uma linha por item em cache, guardado como o próprio JSON da API. */
@Entity(tableName = "item", primaryKeys = ["kind", "id"])
data class Item(val kind: String, val id: String, val parent: String, val author: String, val position: Int, val json: String)

@Dao
interface CacheDao {
    @Query("SELECT json FROM item WHERE kind = :kind AND parent = :parent ORDER BY position")
    fun observe(kind: String, parent: String): Flow<List<String>>

    @Query("SELECT * FROM item WHERE kind = :kind AND id = :id")
    suspend fun get(kind: String, id: String): Item?

    @Upsert suspend fun put(items: List<Item>)

    @Query("DELETE FROM item WHERE kind = :kind AND parent = :parent")
    suspend fun clear(kind: String, parent: String)

    @Query("DELETE FROM item WHERE author = :author")
    suspend fun deleteByAuthor(author: String)

    @Transaction suspend fun replace(kind: String, parent: String, items: List<Item>) {
        clear(kind, parent)
        put(items)
    }
}

@Database(entities = [Item::class], version = 1, exportSchema = false)
abstract class CacheDb : RoomDatabase() {
    abstract fun dao(): CacheDao
}

inline fun <reified T> CacheDao.flow(kind: String, parent: String = ""): Flow<List<T>> =
    observe(kind, parent).map { rows -> rows.mapNotNull { runCatching { json.decodeFromString<T>(it) }.getOrNull() } }

inline fun <reified T> item(kind: String, id: String, value: T, parent: String = "", author: String = "", position: Int = 0) =
    Item(kind, id, parent, author, position, json.encodeToString(kotlinx.serialization.serializer<T>(), value))

/** Altera um item já em cache; não faz nada se ele não estiver lá. */
suspend inline fun <reified T> CacheDao.edit(kind: String, id: String, change: (T) -> T) {
    val row = get(kind, id) ?: return
    val value = change(json.decodeFromString<T>(row.json))
    put(listOf(row.copy(json = json.encodeToString(kotlinx.serialization.serializer<T>(), value))))
}
