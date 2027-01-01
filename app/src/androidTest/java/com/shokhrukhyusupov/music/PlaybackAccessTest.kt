package com.shokhrukhyusupov.music

import android.os.Bundle
import android.os.Process
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.test.platform.app.InstrumentationRegistry
import com.shokhrukhyusupov.music.playback.PlaybackAccess
import org.junit.Assert.*
import org.junit.Test

@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackAccessTest {
    @Test fun controllerPrivilegesAreSeparated() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val context = instrumentation.targetContext
            val player = ExoPlayer.Builder(context).build()
            val session = MediaSession.Builder(context, player).setId("access-test")
                .setCallback(PlaybackAccess).build()
            try {
                fun connect(uid: Int, trusted: Boolean) = PlaybackAccess.onConnect(
                    session, MediaSession.ControllerInfo.createTestOnlyControllerInfo(
                        context.packageName, 42, uid, 1, 1, trusted, Bundle.EMPTY, true,
                    ),
                )
                val foreign = Process.myUid() + 1
                assertFalse(connect(foreign, false).isAccepted)
                val system = connect(foreign, true)
                assertTrue(system.isAccepted)
                assertTrue(system.availablePlayerCommands.contains(Player.COMMAND_PLAY_PAUSE))
                assertTrue(system.availablePlayerCommands.contains(Player.COMMAND_SEEK_TO_NEXT))
                assertFalse(system.availablePlayerCommands.contains(Player.COMMAND_CHANGE_MEDIA_ITEMS))
                assertFalse(system.availablePlayerCommands.contains(Player.COMMAND_GET_TIMELINE))
                assertTrue(system.availableSessionCommands.commands.isEmpty())
                assertTrue(connect(Process.myUid(), false).availablePlayerCommands
                    .contains(Player.COMMAND_CHANGE_MEDIA_ITEMS))
            } finally {
                session.release()
                player.release()
            }
        }
    }
}
