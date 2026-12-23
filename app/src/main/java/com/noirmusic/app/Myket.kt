package com.noirmusic.app

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Official Myket store intents — https://myket.ir/docs/technical/intents/
 *
 * Myket requires published apps to actively use Myket intents (rate & review, app page,
 * in-app details, in-app update check and developer apps). Each intent is launched with
 * Myket's package first so it always opens in Myket when the store is installed, with a
 * normal scheme resolve and the Myket web page as fallbacks.
 */
object Myket {
    const val PACKAGE = "com.noirmusic.app"
    const val MARKET_PACKAGE = "ir.mservices.market"
    const val APP_PAGE = "https://myket.ir/app/$PACKAGE"

    /** myket://comment?id=... — rate & review page */
    const val RATE_URI = "myket://comment?id=$PACKAGE"
    /** myket://details?id=... — app page */
    const val APP_URI = "myket://details?id=$PACKAGE"
    /** myket://download/... — app page and start download */
    const val DOWNLOAD_URI = "myket://download/$PACKAGE"
    /** myket://modal?id=... — in-app details bottom sheet (Myket 10.4.3+) */
    const val MODAL_URI = "myket://modal?id=$PACKAGE"
    /** myket://check-update?id=... — check for a newer version (Myket 9.8.9+) */
    const val UPDATE_URI = "myket://check-update?id=$PACKAGE"
    /** myket://developer/... — all apps by the developer */
    const val DEVELOPER_URI = "myket://developer/$PACKAGE"

    /** Opens the rating / comment page of the app in Myket. */
    fun openRatePage(ctx: Context) = launch(ctx, RATE_URI)

    /** Opens the app's page in Myket. */
    fun openAppPage(ctx: Context) = launch(ctx, APP_URI)

    /** Opens the app's page in Myket and starts the download. */
    fun openDownload(ctx: Context) = launch(ctx, DOWNLOAD_URI)

    /** Shows the in-app details sheet provided by Myket. */
    fun openInAppDetails(ctx: Context) = launch(ctx, MODAL_URI)

    /** Asks Myket to check whether a newer version of the app is available. */
    fun checkUpdate(ctx: Context) = launch(ctx, UPDATE_URI)

    /** Opens the list of apps published by the developer in Myket. */
    fun openDeveloperApps(ctx: Context) = launch(ctx, DEVELOPER_URI)

    /** Shares the app with the Myket store link. */
    fun shareApp(ctx: Context) {
        val text = if (Lang.isFa) "نوار موزیک؛ پخش‌کننده موسیقی سریع و بدون تبلیغ.\n$APP_PAGE"
        else "Noir Music – a fast, ad-free music player.\n$APP_PAGE"
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { ctx.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    private fun launch(ctx: Context, uri: String) {
        val parsed = Uri.parse(uri)
        val candidates = listOf(
            Intent(Intent.ACTION_VIEW, parsed).setPackage(MARKET_PACKAGE),
            Intent(Intent.ACTION_VIEW, parsed),
            Intent(Intent.ACTION_VIEW, Uri.parse(APP_PAGE))
        )
        for (intent in candidates) {
            try {
                ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: Exception) {
                // try the next fallback (generic scheme handler, then the Myket web page)
            }
        }
    }
}
