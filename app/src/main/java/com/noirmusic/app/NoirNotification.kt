package com.noirmusic.app

import android.content.Context
import android.os.Bundle
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import com.google.common.collect.ImmutableList

/**
 * Custom media notification:
 *  - soft, rounded transport icons (our own media3_icon_* overrides + ic_nt_* extras)
 *  - compact view always shows previous / play-pause / next, independent of extra buttons
 *  - RTL-safe: transport icons are auto-mirrored and order follows the layout direction
 *  - dedicated notification channel with a localised name
 */
@UnstableApi
class NoirNotificationProvider(context: Context) : DefaultMediaNotificationProvider(
    context,
    DefaultMediaNotificationProvider.NotificationIdProvider { DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID },
    CHANNEL_ID,
    R.string.notification_channel_name
) {
    init {
        setSmallIcon(R.drawable.ic_stat_noir)
    }

    override fun getMediaButtons(
        session: MediaSession,
        playerCommands: Player.Commands,
        mediaButtonPreferences: ImmutableList<CommandButton>,
        showPauseButton: Boolean
    ): ImmutableList<CommandButton> {
        val out = ImmutableList.builder<CommandButton>()
        val custom = mediaButtonPreferences.filter {
            it.sessionCommand != null && it.sessionCommand!!.commandCode == SessionCommand.COMMAND_CODE_CUSTOM
        }
        // Session custom layout: [mode (shuffle/repeat), favourite]
        val mode = custom.getOrNull(0)
        val fav = custom.getOrNull(1)
        fun compact(index: Int): Bundle = Bundle().apply { putInt(COMMAND_KEY_COMPACT_VIEW_INDEX, index) }

        // Side extras sit outside the transport trio, so the compact view stays balanced.
        if (mode != null) out.add(mode)

        if (playerCommands.containsAny(Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)) {
            out.add(
                CommandButton.Builder(CommandButton.ICON_PREVIOUS)
                    .setPlayerCommand(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                    .setDisplayName(tr("Previous"))
                    .setExtras(compact(0))
                    .build()
            )
        }
        if (playerCommands.contains(Player.COMMAND_PLAY_PAUSE)) {
            out.add(
                CommandButton.Builder(if (showPauseButton) CommandButton.ICON_PAUSE else CommandButton.ICON_PLAY)
                    .setPlayerCommand(Player.COMMAND_PLAY_PAUSE)
                    .setDisplayName(if (showPauseButton) tr("Pause") else tr("Play"))
                    .setExtras(compact(1))
                    .build()
            )
        }
        if (playerCommands.containsAny(Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)) {
            out.add(
                CommandButton.Builder(CommandButton.ICON_NEXT)
                    .setPlayerCommand(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .setDisplayName(tr("Next"))
                    .setExtras(compact(2))
                    .build()
            )
        }

        if (fav != null) out.add(fav)
        return out.build()
    }

    companion object {
        const val CHANNEL_ID = "noir_playback"
    }
}
