package com.noirmusic.app

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Myket store links (rating page and app page).
 *
 * The identifiers are the defaults derived from the app's package name. While the app is waiting
 * for Myket review [ENABLED] stays false and the rows in Settings are shown disabled; set it to
 * true after the app is approved and published to activate them.
 */
object Myket {
    const val ENABLED = false
    const val PACKAGE = "com.noirmusic.app"
    const val APP_PAGE = "https://myket.ir/app/$PACKAGE"
    const val APP_URI = "myket://details?id=$PACKAGE"
    const val RATE_URI = "myket://comment?id=$PACKAGE"
    const val MARKET_RATE_URI = "market://details?id=$PACKAGE"

    /** Opens the rating / comment page of the app in Myket. */
    fun openRatePage(ctx: Context) = launch(ctx, listOf(RATE_URI, MARKET_RATE_URI, APP_PAGE))

    /** Opens the app's page in Myket. */
    fun openAppPage(ctx: Context) = launch(ctx, listOf(APP_URI, APP_PAGE))

    /** Shares the app with a short message and the store link. */
    fun shareApp(ctx: Context) {
        val text = if (Lang.isFa) "نوار موزیک؛ پخش‌کننده موسیقی سریع و بدون تبلیغ.\n$APP_PAGE"
        else "Noir Music – a fast, ad-free music player.\n$APP_PAGE"
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { ctx.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    private fun launch(ctx: Context, uris: List<String>) {
        for (u in uris) {
            try {
                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: Exception) {
                // try the next fallback (market:// then the web page)
            }
        }
    }
}
