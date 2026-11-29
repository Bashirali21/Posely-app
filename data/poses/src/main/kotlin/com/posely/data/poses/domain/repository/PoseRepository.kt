package com.posely.data.poses.domain.repository

import com.posely.data.poses.domain.model.Pose
import com.posely.data.poses.domain.model.PoseCatalog
import com.posely.data.poses.domain.model.PoseOutline
import kotlinx.coroutines.flow.Flow

/** Pose library and saved poses, shared by home, poses and camera. */
interface PoseRepository {
    /**
     * The pose library as it changes: the offline bundle first (or the last downloaded
     * catalog), then the full remote catalog as soon as it is fetched.
     */
    fun getCatalogStream(): Flow<PoseCatalog>

    /** The library right now, for one-off reads. */
    suspend fun getCatalog(): PoseCatalog

    /** One pose by id; null when it is no longer in the catalog. */
    suspend fun getPose(poseId: String): Pose?

    /** The guide for a variant (bundled asset or URL, cached offline); null when it can't be had. */
    suspend fun getOutline(outlinePath: String): PoseOutline?

    /** Ids of poses the user saved, as they change. */
    fun getSavedPoseIdsStream(): Flow<Set<String>>

    suspend fun toggleSaved(poseId: String)
}
