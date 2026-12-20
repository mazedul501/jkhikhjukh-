package com.example.feature_projects

import android.content.Context
import com.example.core.database.CreativeProjectEntity
import com.example.core.database.SonoraDatabase
import com.example.core.model.StudioJsonCodec
import com.example.core.model.StudioProjectConfig
import com.example.core.utils.SonoraPermissions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

data class SavedProjectSummary(
    val id: Long,
    val name: String,
    val categoryKey: String,
    val aspectRatioKey: String,
    val thumbnailUri: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val config: StudioProjectConfig
)

data class MissingAssetReport(
    val missingSongUri: Boolean,
    val missingPhotoUri: Boolean,
    val missingBackgroundUri: Boolean
) {
    val hasMissingAssets: Boolean get() = missingSongUri || missingPhotoUri || missingBackgroundUri
}

class ProjectRepository(
    private val context: Context,
    private val database: SonoraDatabase
) {
    val projectsFlow: Flow<List<SavedProjectSummary>> =
        database.creativeProjectDao().observeProjects().map { entities ->
            entities.map { entity ->
                val decoded = runCatching {
                    StudioJsonCodec.decode(entity.configJson, projectId = entity.id)
                }.getOrElse {
                    StudioProjectConfig(projectId = entity.id, projectName = entity.name)
                }
                SavedProjectSummary(
                    id = entity.id,
                    name = entity.name,
                    categoryKey = entity.categoryKey,
                    aspectRatioKey = entity.aspectRatioKey,
                    thumbnailUri = entity.thumbnailUri,
                    createdAt = entity.createdAt,
                    updatedAt = entity.updatedAt,
                    config = decoded
                )
            }
        }

    suspend fun saveProject(config: StudioProjectConfig): Long {
        val now = System.currentTimeMillis()
        val existing = if (config.projectId > 0L) {
            database.creativeProjectDao().getProjectById(config.projectId)
        } else null
        val json = StudioJsonCodec.encode(config)
        val entity = CreativeProjectEntity(
            id = existing?.id ?: 0L,
            name = config.projectName.ifBlank { "Untitled Project" },
            categoryKey = config.category.key,
            aspectRatioKey = config.aspectRatio.key,
            thumbnailUri = config.photoUri ?: config.backgroundImageUri ?: config.slideshowItems.firstOrNull()?.imageUri,
            configJson = json,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        return database.creativeProjectDao().upsertProject(entity)
    }

    suspend fun renameProject(id: Long, newName: String) {
        val existing = database.creativeProjectDao().getProjectById(id) ?: return
        val decoded = runCatching { StudioJsonCodec.decode(existing.configJson, id) }.getOrNull()
        val updatedJson = decoded?.let { StudioJsonCodec.encode(it.copy(projectName = newName.trim())) }
            ?: existing.configJson
        database.creativeProjectDao().upsertProject(
            existing.copy(
                name = newName.trim(),
                configJson = updatedJson,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun duplicateProject(id: Long): Long? {
        val existing = database.creativeProjectDao().getProjectById(id) ?: return null
        val now = System.currentTimeMillis()
        val copyName = "${existing.name} (Copy)"
        val decoded = runCatching { StudioJsonCodec.decode(existing.configJson, 0L) }.getOrNull()
        val copyJson = decoded?.let { StudioJsonCodec.encode(it.copy(projectId = 0L, projectName = copyName)) }
            ?: existing.configJson
        return database.creativeProjectDao().upsertProject(
            existing.copy(
                id = 0L,
                name = copyName,
                configJson = copyJson,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun deleteProject(id: Long) {
        database.creativeProjectDao().deleteProject(id)
        // Clean up any project-scoped temp files safely
        val projectTempDir = File(context.cacheDir, "project_$id")
        if (projectTempDir.exists()) {
            projectTempDir.deleteRecursively()
        }
    }

    fun inspectMissingAssets(config: StudioProjectConfig): MissingAssetReport {
        return MissingAssetReport(
            missingSongUri = !config.songUri.isNullOrBlank() &&
                !SonoraPermissions.isUriAccessible(context, config.songUri),
            missingPhotoUri = !config.photoUri.isNullOrBlank() &&
                !SonoraPermissions.isUriAccessible(context, config.photoUri),
            missingBackgroundUri = !config.backgroundImageUri.isNullOrBlank() &&
                !SonoraPermissions.isUriAccessible(context, config.backgroundImageUri)
        )
    }
}
