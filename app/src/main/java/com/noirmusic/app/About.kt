package com.noirmusic.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Publisher details shown on the About screen (store listings such as Myket require these). */
object AboutInfo {
    const val DEVELOPER_EN = "Abolfazl Ansari"
    const val DEVELOPER_FA = "ابوالفضل انصاری"
    const val EMAIL = "abolfazlansari42@gmail.com"
    const val CREATED_YEAR = 2026
}

private fun tx(en: String, fa: String) = if (Lang.isFa) fa else en

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "" }
    val year = Lang.digits(AboutInfo.CREATED_YEAR.toString())
    Column(Modifier.fillMaxSize()) {
        TopBar("About Noir Music", onBack)
        LazyColumn(flingBehavior = rememberSmoothFling(), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Column(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val accent = N.accent
                    Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(150.dp)) {
                            drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = .34f), Color.Transparent)), radius = size.minDimension / 2)
                            drawCircle(accent.copy(alpha = .22f), radius = size.minDimension / 2 - 4.dp.toPx(), style = Stroke(1.dp.toPx()))
                        }
                        Image(
                            painterResource(R.drawable.ic_app_icon), null,
                            Modifier.size(104.dp).shadow(22.dp, RoundedCornerShape(26.dp), ambientColor = N.accent, spotColor = N.accent).clip(RoundedCornerShape(26.dp))
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(tx("Noir Music", "نوار موزیک"), color = N.text, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = ls(-.5f))
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.clip(RoundedCornerShape(50)).background(N.panel2.copy(alpha = .7f)).border(1.dp, Color.White.copy(alpha = .09f), RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(N.accent))
                        Spacer(Modifier.width(7.dp))
                        Text(tf("Version %s", Lang.digits(version)), color = N.text.copy(alpha = .85f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillButton("Rate on Myket", { Myket.openRatePage(ctx) }, icon = Icons.Rounded.Star)
                        PillButton("Share app", { Myket.shareApp(ctx) }, icon = Icons.Rounded.Share, primary = false)
                    }
                }
            }
            item {
                AboutCard(Icons.Rounded.Info, tx("About the app", "درباره برنامه")) {
                    AboutText(
                        tx(
                            "Noir Music is a fast, modern, ad-free music player for the songs stored on your phone. It has a queue, playlists, favorites, an equalizer, a sleep timer, speed and pitch control, synced lyrics and a dark theme with accent colors.",
                            "نوار موزیک یک پخش‌کننده موسیقی سریع، مدرن و بدون تبلیغ برای آهنگ‌های ذخیره‌شده روی گوشی شماست. صف پخش، پلی‌لیست، علاقه‌مندی‌ها، اکولایزر، تایمر خواب، تغییر سرعت و زیر و بمی، متن همگام آهنگ و تم تیره با رنگ‌های دلخواه از امکانات آن است."
                        )
                    )
                }
            }
            item {
                AboutCard(Icons.Rounded.Person, tx("Developer", "توسعه‌دهنده")) {
                    AboutLine(tx("Developed by", "توسعه و انتشار"), tx(AboutInfo.DEVELOPER_EN, AboutInfo.DEVELOPER_FA))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                            runCatching {
                                ctx.startActivity(
                                    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${AboutInfo.EMAIL}"))
                                        .putExtra(Intent.EXTRA_SUBJECT, "Noir Music")
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Email, null, tint = N.accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(tx("Contact", "تماس با ما"), color = N.muted, fontSize = 11.sp)
                            Ltr { Text(AboutInfo.EMAIL, color = N.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }
            }
            item {
                AboutCard(Icons.Rounded.Lock, tx("Privacy", "حریم خصوصی")) {
                    AboutText(
                        tx(
                            "• Noir Music does not require an account and contains no ads or analytics.\n" +
                                "• Your music files are only read on your device to build the library. They are never uploaded.\n" +
                                "• Favorites, playlists, play history and settings are stored only on your device. A backup file is created only when you choose Back up.\n" +
                                "• The internet is used only to look up lyrics on LRCLIB (lrclib.net). That request contains the song title, artist, album and duration. Downloaded lyrics are cached on your device and can be cleared in Settings.\n" +
                                "• Storage/audio permission is used to find your songs; notification permission is used to show playback controls.",
                            "• نوار موزیک نیازی به حساب کاربری ندارد و هیچ تبلیغ یا ابزار تحلیل آماری در آن نیست.\n" +
                                "• فایل‌های موسیقی شما فقط روی دستگاه خودتان برای ساخت کتابخانه خوانده می‌شوند و هیچ‌وقت بارگذاری نمی‌شوند.\n" +
                                "• علاقه‌مندی‌ها، پلی‌لیست‌ها، تاریخچه پخش و تنظیمات فقط روی دستگاه شما ذخیره می‌شوند. فایل پشتیبان تنها زمانی ساخته می‌شود که شما «پشتیبان‌گیری» را انتخاب کنید.\n" +
                                "• اینترنت فقط برای دریافت متن آهنگ از LRCLIB (lrclib.net) استفاده می‌شود. این درخواست شامل نام آهنگ، هنرمند، آلبوم و مدت‌زمان است. متن‌های دریافت‌شده روی دستگاه ذخیره می‌شوند و از تنظیمات قابل پاک کردن هستند.\n" +
                                "• مجوز دسترسی به فایل‌های صوتی برای پیدا کردن آهنگ‌ها و مجوز اعلان برای نمایش کنترل‌های پخش استفاده می‌شود."
                        )
                    )
                }
            }
            item {
                AboutCard(Icons.Rounded.Info, tx("Copyright and credits", "حقوق و منابع")) {
                    AboutText(
                        tx(
                            "© $year ${AboutInfo.DEVELOPER_EN}. All rights reserved.\n\nLyrics: LRCLIB (lrclib.net). Built with Jetpack Compose and AndroidX Media3. Persian font: Vazirmatn (SIL Open Font License).",
                            "© $year ${AboutInfo.DEVELOPER_FA}. تمامی حقوق محفوظ است.\n\nمتن آهنگ‌ها: LRCLIB (lrclib.net). ساخته‌شده با Jetpack Compose و AndroidX Media3. فونت فارسی: وزیرمتن (مجوز SIL Open Font License)."
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutCard(icon: ImageVector, title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp).noirPanel(RoundedCornerShape(24.dp)).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(N.accent.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = N.accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(title, color = N.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun AboutText(text: String) {
    Text(text, color = N.text.copy(alpha = .85f), fontSize = 13.sp, lineHeight = 22.sp, textAlign = TextAlign.Start)
}

@Composable
private fun AboutLine(label: String, value: String) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(label, color = N.muted, fontSize = 11.sp)
        Text(value, color = N.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}
