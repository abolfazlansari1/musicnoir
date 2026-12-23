package com.noirmusic.app

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import java.util.Locale

/**
 * In-app language (Persian / English). The code is Compose state, so every screen that calls [t]
 * recomposes the moment the language changes. It is persisted in the same SharedPreferences file as
 * the rest of the settings (key "language"); Persian is the default.
 */
object Lang {
    const val FA = "fa"
    const val EN = "en"

    private var code by mutableStateOf(FA)
    val current: String get() = code
    val isFa: Boolean get() = code == FA

    fun init(context: Context) {
        val saved = context.applicationContext
            .getSharedPreferences("noir_preferences", Context.MODE_PRIVATE)
            .getString("language", FA)
        code = if (saved == EN) EN else FA
    }

    fun set(newCode: String) { code = if (newCode == EN) EN else FA }

    /** Western digits -> Persian digits when the UI is Persian. */
    fun digits(s: String): String {
        if (!isFa) return s
        val sb = StringBuilder(s.length)
        for (ch in s) sb.append(if (ch in '0'..'9') '\u06F0' + (ch - '0') else ch)
        return sb.toString()
    }

    fun num(n: Number): String = digits(n.toString())

    fun dec(v: Float, places: Int): String {
        val s = String.format(Locale.US, "%.${places}f", v)
        return if (isFa) digits(s).replace('.', '\u066B') else s
    }

    /** True when [s] is one of the localized "Unknown ..." placeholders. */
    fun isUnknown(s: String): Boolean = s.startsWith("Unknown") || s == FaStrings["Unknown title"] || s == FaStrings["Unknown artist"] || s == FaStrings["Unknown album"]
}

/** Translate an English UI string. Unknown keys fall back to the English text. */
fun t(en: String): String = if (Lang.isFa) (FaStrings[en] ?: en) else en

/** Same as [t]; use it where a local variable named `t` (e.g. a track) shadows the function. */
fun tr(en: String): String = t(en)

/** Translate a template that uses %s placeholders; numeric args get Persian digits when needed. */
fun tf(en: String, vararg args: Any?): String {
    val shown = args.map { if (it is Number) Lang.num(it) else it }.toTypedArray()
    return runCatching { String.format(Locale.US, t(en), *shown) }.getOrDefault(en)
}

/** Letter spacing breaks the joined letters of Persian script, so it is dropped in Persian. */
fun ls(v: Float): TextUnit = if (Lang.isFa) 0.sp else v.sp

/** Mirror a directional icon (chevrons, arrows) in right-to-left layouts. */
fun Modifier.mirrorRtl(): Modifier = if (Lang.isFa) this.scale(-1f, 1f) else this

/** Media controls and seek bars keep their left-to-right order in both languages. */
@Composable
fun Ltr(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr, content = content)
}

/**
 * Loads Vazirmatn from app/src/main/assets/fonts/ when the files are there:
 * Vazirmatn-Regular.ttf, Vazirmatn-Medium.ttf, Vazirmatn-SemiBold.ttf, Vazirmatn-Bold.ttf (any subset).
 * Returns null when none are found, and the system Persian font is used instead.
 */
fun loadAppFont(ctx: Context): FontFamily? = runCatching {
    val have = ctx.assets.list("fonts")?.toSet().orEmpty()
    val fonts = listOf(
        "Vazirmatn-Regular.ttf" to FontWeight.Normal,
        "Vazirmatn-Medium.ttf" to FontWeight.Medium,
        "Vazirmatn-SemiBold.ttf" to FontWeight.SemiBold,
        "Vazirmatn-Bold.ttf" to FontWeight.Bold
    ).filter { it.first in have }.map { (file, w) -> Font("fonts/$file", ctx.assets, w) }
    if (fonts.isEmpty()) null else FontFamily(fonts)
}.getOrNull()

fun Typography.withFont(f: FontFamily?): Typography = if (f == null) this else copy(
    displayLarge = displayLarge.copy(fontFamily = f), displayMedium = displayMedium.copy(fontFamily = f), displaySmall = displaySmall.copy(fontFamily = f),
    headlineLarge = headlineLarge.copy(fontFamily = f), headlineMedium = headlineMedium.copy(fontFamily = f), headlineSmall = headlineSmall.copy(fontFamily = f),
    titleLarge = titleLarge.copy(fontFamily = f), titleMedium = titleMedium.copy(fontFamily = f), titleSmall = titleSmall.copy(fontFamily = f),
    bodyLarge = bodyLarge.copy(fontFamily = f), bodyMedium = bodyMedium.copy(fontFamily = f), bodySmall = bodySmall.copy(fontFamily = f),
    labelLarge = labelLarge.copy(fontFamily = f), labelMedium = labelMedium.copy(fontFamily = f), labelSmall = labelSmall.copy(fontFamily = f)
)

val FaStrings: Map<String, String> = mapOf(
    // navigation / titles
    "Home" to "خانه", "Library" to "کتابخانه", "Search" to "جستجو", "Settings" to "تنظیمات",
    "Songs" to "آهنگ‌ها", "Albums" to "آلبوم‌ها", "Artists" to "هنرمندان", "Folders" to "پوشه‌ها",
    "Playlists" to "پلی‌لیست‌ها", "Recent" to "اخیر", "Favorites" to "علاقه‌مندی‌ها",
    "Recently played" to "اخیراً پخش‌شده", "Most played" to "پرپخش‌ترین‌ها", "Equalizer" to "اکولایزر",
    "NOIR MUSIC" to "نوار موزیک", "MUSIC PLAYER" to "پخش‌کننده موسیقی", "Noir Music" to "نوار موزیک",
    "Album" to "آلبوم", "Artist" to "هنرمند", "Folder" to "پوشه", "Playlist" to "پلی‌لیست", "Title" to "عنوان",

    // home
    "Good night" to "شب بخیر", "Good morning" to "صبح بخیر", "Good afternoon" to "ظهر بخیر", "Good evening" to "عصر بخیر",
    "Shuffle all" to "پخش تصادفی همه", "Jump back in" to "ادامه پخش", "See all" to "مشاهده همه",
    "Recently added" to "اخیراً اضافه‌شده", "NOW PLAYING" to "در حال پخش", "CONTINUE LISTENING" to "ادامه گوش دادن",
    "Play" to "پخش", "Pause" to "توقف",
    "Music access required" to "دسترسی به موسیقی لازم است",
    "Allow audio access so Noir Music can find the songs on this device." to "اجازه دسترسی به فایل‌های صوتی را بدهید تا نوار موزیک آهنگ‌های این دستگاه را پیدا کند.",
    "Allow access" to "اجازه دسترسی", "No music found" to "موسیقی‌ای پیدا نشد",
    "Add songs to this device, or lower the minimum duration in Settings." to "آهنگ به دستگاه اضافه کنید یا حداقل مدت‌زمان را در تنظیمات کاهش دهید.",
    "Rescan" to "اسکن دوباره",
    "Allow audio access to see your library." to "برای دیدن کتابخانه، اجازه دسترسی به فایل‌های صوتی را بدهید.",

    // library
    "Scanning…" to "در حال اسکن…", "No songs" to "آهنگی نیست", "Songs on this device appear here." to "آهنگ‌های این دستگاه اینجا نمایش داده می‌شوند.",
    "Sort" to "مرتب‌سازی", "Date added" to "تاریخ افزودن", "Duration" to "مدت‌زمان",
    "No albums" to "آلبومی نیست", "Albums are built from your songs' tags." to "آلبوم‌ها از برچسب‌های آهنگ‌های شما ساخته می‌شوند.",
    "Name" to "نام", "Grid view" to "نمایش شبکه‌ای", "List view" to "نمایش فهرستی",
    "No artists" to "هنرمندی نیست", "Artists are built from your songs' tags." to "هنرمندان از برچسب‌های آهنگ‌های شما ساخته می‌شوند.",
    "No folders" to "پوشه‌ای نیست", "Folders appear when songs are found." to "با پیدا شدن آهنگ‌ها، پوشه‌ها نمایش داده می‌شوند.",
    "Hide folder" to "پنهان کردن پوشه",
    "%s songs • %s albums" to "%s آهنگ • %s آلبوم", "%s songs • %s" to "%s آهنگ • %s",
    "%s • %s songs • %s" to "%s • %s آهنگ • %s",
    "1 song" to "۱ آهنگ", "%s songs" to "%s آهنگ",
    "New playlist" to "پلی‌لیست جدید", "No playlists yet" to "هنوز پلی‌لیستی نیست",
    "Create one here, or choose Add to playlist from any song's menu." to "اینجا یکی بسازید یا از منوی هر آهنگ «افزودن به پلی‌لیست» را بزنید.",
    "%s not found" to "%s پیدا نشد", "It may have been removed from the device." to "ممکن است از دستگاه حذف شده باشد.", "Go back" to "بازگشت",
    "Tap the heart on any song to add it here." to "روی قلب هر آهنگ بزنید تا اینجا اضافه شود.",
    "Songs you play will show up here." to "آهنگ‌هایی که پخش کنید اینجا نمایش داده می‌شوند.",
    "Play some songs to build this list." to "چند آهنگ پخش کنید تا این فهرست ساخته شود.",
    "Add songs from the ⋮ menu on any track." to "از منوی ⋮ هر آهنگ، آهنگ اضافه کنید.",
    "Rename" to "تغییر نام", "Delete playlist" to "حذف پلی‌لیست", "Remove from playlist" to "حذف از پلی‌لیست",
    "Rename playlist" to "تغییر نام پلی‌لیست", "Save" to "ذخیره", "Playlist name" to "نام پلی‌لیست",
    "Delete playlist?" to "پلی‌لیست حذف شود؟", "\"%s\" will be removed. Your songs are not deleted." to "«%s» حذف می‌شود. آهنگ‌های شما حذف نمی‌شوند.",
    "Delete" to "حذف", "Cancel" to "لغو", "No songs here." to "اینجا آهنگی نیست.",
    "Add all to playlist" to "افزودن همه به پلی‌لیست", "Nothing here yet" to "هنوز چیزی اینجا نیست",
    "Enter a unique name" to "نامی یکتا وارد کنید", "Create" to "ایجاد",

    // search
    "Songs, artists, albums" to "آهنگ، هنرمند، آلبوم", "Clear" to "پاک کردن", "Search your library" to "جستجو در کتابخانه",
    "Type a song, artist or album name. Persian and Arabic letters match each other." to "نام آهنگ، هنرمند یا آلبوم را بنویسید. حروف فارسی و عربی با هم یکسان جستجو می‌شوند.",
    "Recent searches" to "جستجوهای اخیر", "No results" to "نتیجه‌ای یافت نشد",
    "Nothing matches \"%s\"." to "هیچ نتیجه‌ای برای «%s» پیدا نشد.", "Songs (%s)" to "آهنگ‌ها (%s)",

    // settings
    "Language" to "زبان / Language",
    "Appearance" to "ظاهر", "Accent color" to "رنگ اصلی", "Violet" to "بنفش", "Blue" to "آبی", "Rose" to "صورتی",
    "Mint" to "سبز نعنایی", "Amber" to "کهربایی", "Crimson" to "سرخ", "Material You" to "متریال یو",
    "Pure black background" to "پس‌زمینه مشکی خالص", "Saves battery on OLED screens" to "در نمایشگرهای OLED باتری کمتری مصرف می‌کند",
    "Behavior" to "رفتار", "Open the app on" to "باز شدن برنامه روی",
    "Keep screen on in player" to "روشن ماندن صفحه در پخش‌کننده",
    "Stops the display from turning off while Now Playing is open" to "تا زمانی که صفحه پخش باز است، نمایشگر خاموش نمی‌شود",
    "Haptic feedback" to "بازخورد لرزشی", "Short vibration on long-press and play/pause" to "لرزش کوتاه هنگام فشار طولانی و پخش/توقف",
    "Playback" to "پخش", "Sleep timer" to "تایمر خواب", "Stops after this song" to "پس از این آهنگ متوقف می‌شود",
    "Stops in %s" to "%s دیگر متوقف می‌شود", "Off" to "خاموش", "On" to "روشن",
    "Speed and pitch" to "سرعت و زیر و بمی", "Speed %s×  •  Pitch %s×" to "سرعت %s×  •  زیر و بمی %s×",
    "Speed" to "سرعت", "Pitch" to "زیر و بمی",
    "Skip silence" to "رد کردن سکوت", "Jump over silent parts of tracks" to "بخش‌های بی‌صدای آهنگ‌ها را رد می‌کند",
    "Presets, bands, bass boost, virtualizer" to "پریست‌ها، باندها، تقویت باس، صدای فراگیر",
    "Hide songs shorter than" to "پنهان کردن آهنگ‌های کوتاه‌تر از", "Show all" to "نمایش همه", "%s s" to "%s ثانیه",
    "Include non-music audio" to "شامل فایل‌های صوتی غیرموسیقی", "Voice notes, recordings and similar files" to "پیام‌های صوتی، ضبط‌ها و فایل‌های مشابه",
    "Rescan library" to "اسکن دوباره کتابخانه", "%s songs • %s albums • %s artists" to "%s آهنگ • %s آلبوم • %s هنرمند",
    "Hidden: %s" to "پنهان: %s", "Show" to "نمایش",
    "Data" to "داده‌ها", "Back up favorites and playlists" to "پشتیبان‌گیری از علاقه‌مندی‌ها و پلی‌لیست‌ها",
    "Saves a file you can restore after reinstalling" to "فایلی ذخیره می‌کند که پس از نصب دوباره می‌توانید بازیابی کنید",
    "Restore from backup" to "بازیابی از پشتیبان", "Merges favorites and playlists from a backup file" to "علاقه‌مندی‌ها و پلی‌لیست‌های فایل پشتیبان را ادغام می‌کند",
    "Clear play history" to "پاک کردن تاریخچه پخش", "Recently played and most played lists" to "فهرست‌های اخیراً پخش‌شده و پرپخش‌ترین",
    "Play history cleared" to "تاریخچه پخش پاک شد", "Clear saved lyrics" to "پاک کردن متن‌های ذخیره‌شده",
    "Downloaded lyrics are re-fetched when needed" to "متن‌های دانلودشده در صورت نیاز دوباره دریافت می‌شوند", "Saved lyrics cleared" to "متن‌های ذخیره‌شده پاک شد",
    "About" to "درباره", "About Noir Music" to "درباره نوار موزیک", "Version %s" to "نسخه %s", "Lyrics" to "متن آهنگ",
    "Provided by LRCLIB (lrclib.net)" to "ارائه‌شده توسط LRCLIB (lrclib.net)",

    // equalizer
    "Reset" to "بازنشانی", "Audio effects" to "افکت‌های صوتی", "Not available on this device" to "در این دستگاه در دسترس نیست",
    "Custom" to "سفارشی", "Bass boost" to "تقویت باس", "Virtualizer" to "صدای فراگیر", "Loudness boost" to "تقویت بلندی صدا",
    "Effects are applied by the Android audio engine. Support differs between devices." to "افکت‌ها توسط موتور صوتی اندروید اعمال می‌شوند. پشتیبانی در دستگاه‌های مختلف متفاوت است.",
    "Normal" to "نرمال", "Classical" to "کلاسیک", "Dance" to "رقص", "Flat" to "تخت", "Folk" to "فولک",
    "Heavy Metal" to "هوی متال", "Hip Hop" to "هیپ‌هاپ", "Jazz" to "جاز", "Pop" to "پاپ", "Rock" to "راک",

    // track rows, menus, dialogs
    "More" to "بیشتر", "Back" to "بازگشت", "Cancel selection" to "لغو انتخاب", "%s selected" to "%s انتخاب‌شده", "Select all" to "انتخاب همه",
    "Play next" to "پخش بعدی", "Add to queue" to "افزودن به صف", "Add to playlist" to "افزودن به پلی‌لیست",
    "Favorite" to "علاقه‌مندی", "Shuffle playback" to "پخش تصادفی",
    "Remove from favorites" to "حذف از علاقه‌مندی‌ها", "Add to favorites" to "افزودن به علاقه‌مندی‌ها",
    "Go to album" to "رفتن به آلبوم", "Go to artist" to "رفتن به هنرمند", "Share" to "اشتراک‌گذاری", "Share song" to "اشتراک‌گذاری آهنگ",
    "Details" to "جزئیات", "Delete from device" to "حذف از دستگاه", "Close" to "بستن",
    "Year" to "سال", "Format" to "قالب", "Size" to "حجم", "Added" to "تاریخ افزودن", "MB" to "مگابایت", "KB" to "کیلوبایت",
    "Delete song?" to "آهنگ حذف شود؟", "\"%s\" will be permanently deleted from this device." to "«%s» برای همیشه از این دستگاه حذف می‌شود.",
    "Add %s songs to playlist" to "افزودن %s آهنگ به پلی‌لیست",
    "Queue" to "صف پخش", "Clear upcoming" to "پاک کردن بعدی‌ها", "Queue is empty" to "صف خالی است",
    "Play a song or add some with Add to queue." to "یک آهنگ پخش کنید یا با «افزودن به صف» آهنگ اضافه کنید.",
    "Remove" to "حذف", "Drag to reorder" to "برای تغییر ترتیب بکشید", "Save queue as playlist" to "ذخیره صف به‌عنوان پلی‌لیست",
    "Playback stops after this song" to "پخش پس از این آهنگ متوقف می‌شود", "Playback stops in %s" to "پخش %s دیگر متوقف می‌شود",
    "Choose when playback should stop" to "زمان توقف پخش را انتخاب کنید", "%s min" to "%s دقیقه", "End of song" to "پایان آهنگ",
    "Turn off timer" to "خاموش کردن تایمر", "Done" to "تمام",

    // now playing
    "Close player" to "بستن پخش‌کننده", "%s of %s" to "%s از %s", "Shuffle" to "تصادفی", "Previous" to "قبلی", "Next" to "بعدی",
    "Repeat" to "تکرار", "Repeat one" to "تکرار یک آهنگ", "Repeat all" to "تکرار همه", "UP NEXT" to "بعدی در صف",
    "Try again" to "تلاش دوباره", "Import .lrc or .txt file" to "وارد کردن فایل .lrc یا .txt",
    "Synced lyrics • tap a line to jump • %s" to "متن همگام • برای پرش روی یک خط بزنید • %s", "Plain lyrics • %s" to "متن ساده • %s",
    "Import a different lyrics file" to "وارد کردن فایل متن دیگر", "Saved" to "ذخیره‌شده",

    // messages
    "Folder hidden. Show it again in Settings" to "پوشه پنهان شد. از تنظیمات دوباره نمایش دهید",
    "%s songs will play next" to "%s آهنگ بعداً پخش می‌شوند", "Added %s songs to favorites" to "%s آهنگ به علاقه‌مندی‌ها اضافه شد",
    "Backup saved" to "پشتیبان ذخیره شد", "Backup failed" to "پشتیبان‌گیری ناموفق بود", "Could not read the file" to "خواندن فایل ممکن نشد",
    "Backup restored" to "پشتیبان بازیابی شد", "This is not a valid backup file" to "این فایل پشتیبان معتبر نیست",
    "That file could not be read." to "خواندن این فایل ممکن نشد.", "Playing next" to "بعدی پخش می‌شود", "Added to queue" to "به صف اضافه شد",
    "Added %s songs to queue" to "%s آهنگ به صف اضافه شد", "Removed from favorites" to "از علاقه‌مندی‌ها حذف شد",
    "Added to favorites" to "به علاقه‌مندی‌ها اضافه شد", "Playlist created" to "پلی‌لیست ساخته شد",
    "Saved to \"%s\"" to "در «%s» ذخیره شد", "Added to \"%s\"" to "به «%s» اضافه شد", "Added %s songs to \"%s\"" to "%s آهنگ به «%s» اضافه شد",
    "No lyrics found for this track." to "متنی برای این آهنگ پیدا نشد.", "This track is instrumental." to "این آهنگ بی‌کلام است.",
    "Could not load lyrics. Check your internet connection." to "بارگذاری متن ممکن نشد. اتصال اینترنت را بررسی کنید.",
    "Lyrics could not be read." to "متن آهنگ خوانده نشد.",
    "Unknown title" to "عنوان نامشخص", "Unknown artist" to "هنرمند نامشخص", "Unknown album" to "آلبوم نامشخص",
    "Various artists" to "هنرمندان مختلف", "Internal storage" to "حافظه داخلی", "External" to "خارجی",

    // 3.18 redesign additions
    "%s songs • %s artists" to "%s آهنگ • %s هنرمند",
    "Presets" to "پریست‌ها", "Equalizer curve" to "نمودار اکولایزر", "Enhancements" to "افزایش کیفیت صدا",

    // 3.20 covers, editing, Myket and polish
    "Your playlists" to "پلی‌لیست‌های شما", "Browse" to "مرور", "Group your favourite songs" to "آهنگ‌های محبوبت را دسته‌بندی کن",
    "Change cover" to "تغییر کاور", "Remove cover" to "حذف کاور", "Choose cover" to "انتخاب کاور",
    "Edit title & cover" to "ویرایش نام و کاور", "Title and cover" to "نام و کاور آهنگ", "Song title" to "نام آهنگ",
    "The original file on your device is not modified." to "فایل اصلی روی دستگاه شما تغییر نمی‌کند.",
    "Title updated" to "نام آهنگ تغییر کرد", "Cover updated" to "کاور آهنگ تغییر کرد", "Cover removed" to "کاور آهنگ حذف شد",
    "Playlist cover updated" to "کاور پلی‌لیست تغییر کرد", "Playlist cover removed" to "کاور پلی‌لیست حذف شد",
    "Could not load that image" to "خواندن این تصویر ممکن نشد",
    "Myket" to "مایکت", "Rate on Myket" to "امتیاز به برنامه در مایکت", "Noir Music on Myket" to "نوار موزیک در مایکت",
    "Available after the app is published on Myket" to "پس از انتشار برنامه در مایکت فعال می‌شود",
    "Open the Myket page and rate Noir Music" to "باز کردن صفحه برنامه در مایکت و ثبت امتیاز",
    "Open the app page in Myket" to "باز کردن صفحه برنامه در مایکت", "Coming soon" to "به‌زودی",
    "Artwork cache" to "حافظه موقت کاورها", "Artwork cache cleared" to "حافظه موقت کاورها پاک شد",
    "Share Noir Music" to "هم‌رسانی نوار موزیک", "Tell your friends about the app" to "برنامه را به دوستانتان معرفی کنید", "Share app" to "هم‌رسانی برنامه",

    // 3.22 active Myket intents
    "Check for updates" to "بررسی به‌روزرسانی", "Check Myket for a newer version" to "بررسی وجود نسخه جدید در مایکت",
    "More apps by the developer" to "دیگر برنامه‌های توسعه‌دهنده", "See the developer's apps in Myket" to "مشاهده برنامه‌های توسعه‌دهنده در مایکت"
)
