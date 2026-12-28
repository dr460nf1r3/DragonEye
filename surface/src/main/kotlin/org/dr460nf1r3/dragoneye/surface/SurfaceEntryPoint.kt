package org.dr460nf1r3.dragoneye.surface

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDisplay
import org.dr460nf1r3.dragoneye.core.surface.SurfaceFollower
import org.dr460nf1r3.dragoneye.core.surface.SurfaceRefresh
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScenes
import org.dr460nf1r3.dragoneye.core.surface.SurfaceStore
import org.dr460nf1r3.dragoneye.core.surface.SurfaceWork
import org.dr460nf1r3.dragoneye.surface.text.SurfaceText
import java.time.Clock

/** What this module needs from the app. Android or a library creates most classes here, so Hilt cannot fill them. */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface SurfaceEntryPoint {
    fun surfaceStore(): SurfaceStore

    fun scenes(): SurfaceScenes

    fun refresh(): SurfaceRefresh

    fun follower(): SurfaceFollower

    fun display(): SurfaceDisplay

    fun surfaceWork(): SurfaceWork

    fun surfaceLinks(): SurfaceLinks

    fun text(): SurfaceText

    fun clock(): Clock

    fun logger(): Logger
}

internal val Context.surfaces: SurfaceEntryPoint
    get() = EntryPointAccessors.fromApplication<SurfaceEntryPoint>(this)
