package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.data.model.CategoryGroup
import com.example.data.model.ImageSubjectType
import com.example.data.model.ReferenceStatus
import com.example.data.model.SyncStatus
import kotlinx.coroutines.flow.Flow

class RoomTypeConverters {
    @TypeConverter fun fromReferenceStatus(v: ReferenceStatus): String = v.name
    @TypeConverter fun toReferenceStatus(v: String): ReferenceStatus =
        ReferenceStatus.entries.firstOrNull { it.name == v } ?: ReferenceStatus.UPLOADED

    @TypeConverter fun fromSubjectType(v: ImageSubjectType): String = v.name
    @TypeConverter fun toSubjectType(v: String): ImageSubjectType =
        ImageSubjectType.entries.firstOrNull { it.name == v } ?: ImageSubjectType.UNCERTAIN

    @TypeConverter fun fromSyncStatus(v: SyncStatus): String = v.name
    @TypeConverter fun toSyncStatus(v: String): SyncStatus =
        SyncStatus.entries.firstOrNull { it.name == v } ?: SyncStatus.LOCAL_ONLY

    @TypeConverter fun fromCategoryGroup(v: CategoryGroup): String = v.name
    @TypeConverter fun toCategoryGroup(v: String): CategoryGroup =
        CategoryGroup.entries.firstOrNull { it.name == v } ?: CategoryGroup.OTHER
}

@Dao
interface ReferenceDao {
    @Query("SELECT * FROM `references` ORDER BY createdAt DESC")
    fun observeAllReferences(): Flow<List<ReferenceEntity>>

    @Query("SELECT * FROM `references`")
    suspend fun getAllReferencesOnce(): List<ReferenceEntity>

    @Query("SELECT * FROM `references` WHERE id = :id")
    fun observeReference(id: String): Flow<ReferenceEntity?>

    @Query("SELECT * FROM `references` WHERE id = :id")
    suspend fun getReferenceById(id: String): ReferenceEntity?

    @Query("SELECT * FROM `references` WHERE isFavorite = 1 ORDER BY updatedAt DESC")
    fun observeFavorites(): Flow<List<ReferenceEntity>>

    @Query("SELECT * FROM `references` WHERE isInboxItem = 1 OR status != 'SAVED' ORDER BY createdAt DESC")
    fun observeInbox(): Flow<List<ReferenceEntity>>

    @Query("SELECT * FROM `references` WHERE lastViewedAt IS NOT NULL ORDER BY lastViewedAt DESC LIMIT 10")
    fun observeRecentlyViewed(): Flow<List<ReferenceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReference(ref: ReferenceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReferences(refs: List<ReferenceEntity>)

    @Update
    suspend fun updateReference(ref: ReferenceEntity)

    @Query("UPDATE `references` SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE `references` SET lastViewedAt = :viewedAt WHERE id = :id")
    suspend fun markViewed(id: String, viewedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM `references` WHERE id = :id")
    suspend fun deleteReferenceById(id: String)

    @Query("DELETE FROM `references`")
    suspend fun clearAllReferences()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    suspend fun getCategoriesOnce(): List<CategoryEntity>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun countCategories(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<CategoryEntity>)

    @Delete
    suspend fun deleteCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: String)
}

@Dao
interface CollectionDao {
    @Query("SELECT * FROM collections ORDER BY updatedAt DESC")
    fun observeCollections(): Flow<List<CollectionEntity>>

    @Query("SELECT * FROM collections")
    suspend fun getCollectionsOnce(): List<CollectionEntity>

    @Query("SELECT * FROM collections WHERE id = :id")
    fun observeCollection(id: String): Flow<CollectionEntity?>

    @Query("SELECT * FROM collection_references")
    fun observeAllCrossRefs(): Flow<List<CollectionReferenceCrossRef>>

    @Query("SELECT * FROM collection_references")
    suspend fun getAllCrossRefsOnce(): List<CollectionReferenceCrossRef>

    @Query("SELECT collectionId FROM collection_references WHERE referenceId = :referenceId")
    fun observeCollectionIdsForReference(referenceId: String): Flow<List<String>>

    @Query("SELECT r.* FROM `references` r INNER JOIN collection_references cr ON r.id = cr.referenceId WHERE cr.collectionId = :collectionId ORDER BY cr.addedAt DESC")
    fun observeReferencesInCollection(collectionId: String): Flow<List<ReferenceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollection(collection: CollectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollections(collections: List<CollectionEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addReferenceToCollection(crossRef: CollectionReferenceCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addCrossRefs(crossRefs: List<CollectionReferenceCrossRef>)

    @Query("DELETE FROM collection_references WHERE collectionId = :collectionId AND referenceId = :referenceId")
    suspend fun removeReferenceFromCollection(collectionId: String, referenceId: String)

    @Query("DELETE FROM collections WHERE id = :id")
    suspend fun deleteCollectionById(id: String)
}

@Database(
    entities = [
        ReferenceEntity::class,
        CategoryEntity::class,
        CollectionEntity::class,
        CollectionReferenceCrossRef::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(RoomTypeConverters::class)
abstract class ThreadVaultDatabase : RoomDatabase() {
    abstract fun referenceDao(): ReferenceDao
    abstract fun categoryDao(): CategoryDao
    abstract fun collectionDao(): CollectionDao
}
