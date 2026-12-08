package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.CategoryGroup
import com.example.data.model.ImageSubjectType
import com.example.data.model.ReferenceStatus
import com.example.data.model.SyncStatus
import java.util.UUID

@Entity(tableName = "references")
data class ReferenceEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val originalFileName: String,
    val imagePath: String,
    val thumbnailPath: String,
    val sourceImagePath: String? = null,
    val sha256Hash: String,
    val perceptualDHash: String,
    val colorHistogramJson: String,
    val imageWidth: Int,
    val imageHeight: Int,
    val fileSizeBytes: Long,
    val status: ReferenceStatus = ReferenceStatus.UPLOADED,
    val errorMessage: String? = null,
    val subjectType: ImageSubjectType = ImageSubjectType.UNCERTAIN,
    val mainCategory: String? = null,
    val subcategoriesJson: String = "[]",
    val designCategoriesJson: String = "[]",
    val tagsJson: String = "[]",
    val colorPaletteJson: String = "[]",
    val garmentCharacteristicsJson: String = "{}",
    val ocrDataJson: String = "{}",
    val detectedItemsJson: String = "[]",
    val manufacturingNotesJson: String = "{}",
    val personalNotes: String = "",
    val sourcePlatform: String? = null,
    val sourceUrl: String? = null,
    val confidenceScore: Float = 0f,
    val uncertainFieldsJson: String = "[]",
    val isSampleAi: Boolean = true,
    val isFavorite: Boolean = false,
    val isInboxItem: Boolean = false,
    val lastViewedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val group: CategoryGroup,
    val parentId: String? = null,
    val sortOrder: Int = 0,
    val isCustom: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val notes: String = "",
    val coverReferenceId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

@Entity(
    tableName = "collection_references",
    primaryKeys = ["collectionId", "referenceId"],
    foreignKeys = [
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collectionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ReferenceEntity::class,
            parentColumns = ["id"],
            childColumns = ["referenceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("referenceId")]
)
data class CollectionReferenceCrossRef(
    val collectionId: String,
    val referenceId: String,
    val addedAt: Long = System.currentTimeMillis()
)
