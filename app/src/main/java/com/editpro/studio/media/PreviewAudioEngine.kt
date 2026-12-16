package com.editpro.studio.media

import android.media.MediaPlayer
import com.editpro.studio.model.MediaAsset
import com.editpro.studio.model.ResolvedClip
import com.editpro.studio.model.TimelineClip
import com.editpro.studio.model.TimelineEngine
import com.editpro.studio.model.TimelineTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Plays timeline audio clips in sync with the preview playhead, applying per-clip volume,
 * fades, and automation envelopes.
 */
class PreviewAudioEngine {

    private val active = CopyOnWriteArrayList<Pair<MediaPlayer, TimelineClip>>()
    private var scheduler: Job? = null

    fun stop() {
        scheduler?.cancel()
        scheduler = null
        val snapshot = active.toList()
        active.clear()
        snapshot.forEach { (player, _) -> release(player) }
    }

    fun start(
        scope: CoroutineScope,
        clips: List<ResolvedClip>,
        assets: Map<String, MediaAsset>,
        audibleTracks: Set<TimelineTrack>,
        fromSec: Double
    ) {
        stop()
        val eligible = clips.filter { rc ->
            val clip = rc.clip
            clip.track.isAudio &&
                clip.track in audibleTracks &&
                rc.end > fromSec &&
                clip.assetId?.let { assets[it]?.localPath }?.let { File(it).exists() } == true
        }
        if (eligible.isEmpty()) return

        val parentJob = SupervisorJob(scope.coroutineContext[Job])
        scheduler = parentJob
        val playbackScope = CoroutineScope(scope.coroutineContext + parentJob)

        for (rc in eligible) {
            val clip = rc.clip
            val path = clip.assetId?.let { assets[it]?.localPath } ?: continue
            playbackScope.launch {
                val delayMs = ((rc.start - fromSec) * 1000.0).toLong()
                if (delayMs > 0L) delay(delayMs)

                val speed = clip.speed.coerceIn(0.25, 4.0)
                val offsetSec = clip.trimIn + (fromSec - rc.start).coerceAtLeast(0.0) * speed
                val player = withContext(Dispatchers.IO) {
                    val p = MediaPlayer()
                    try {
                        p.setDataSource(path)
                        p.prepare()
                        p.seekTo((offsetSec * 1000.0).toLong().toInt().coerceAtLeast(0))
                        val gain = gainFor(clip, (fromSec - rc.start).coerceAtLeast(0.0), rc.duration)
                        p.setVolume(gain, gain)
                        p
                    } catch (_: Exception) {
                        release(p)
                        null
                    }
                } ?: return@launch

                if (!parentJob.isActive) {
                    release(player)
                    return@launch
                }

                try {
                    player.start()
                    if (speed != 1.0) {
                        runCatching {
                            player.playbackParams = player.playbackParams.setSpeed(speed.toFloat())
                        }
                    }
                    active.add(player to clip)
                } catch (_: Exception) {
                    release(player)
                }
            }
        }
    }

    fun updateVolumes(clips: List<ResolvedClip>, playheadSec: Double) {
        val byId = clips.associateBy { it.clip.id }
        val toRemove = mutableListOf<Pair<MediaPlayer, TimelineClip>>()
        for (entry in active) {
            val (player, clip) = entry
            val rc = byId[clip.id]
            if (rc == null || playheadSec > rc.end) {
                release(player)
                toRemove.add(entry)
                continue
            }
            if (playheadSec < rc.start) continue
            val gain = gainFor(rc.clip, playheadSec - rc.start, rc.duration)
            runCatching { player.setVolume(gain, gain) }
        }
        if (toRemove.isNotEmpty()) {
            active.removeAll(toRemove.toSet())
        }
    }

    private fun gainFor(clip: TimelineClip, localSec: Double, durationSec: Double): Float {
        val base = (clip.volume / 100.0).coerceIn(0.0, 2.0)
        val envelope = TimelineEngine.audioEnvelope(clip, localSec, durationSec)
        return (base * envelope).coerceIn(0.0, 1.0).toFloat()
    }

    private fun release(player: MediaPlayer) {
        runCatching { if (player.isPlaying) player.stop() }
        runCatching { player.reset() }
        runCatching { player.release() }
    }
}
