package com.noirmusic.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Noir design kit.
 * A small, disciplined set of primitives shared by every screen:
 *  - one accent colour + neutral ink surfaces (no rainbow cards)
 *  - micro eyebrows with wide tracking + tight extra-bold display titles
 *  - "glass" panels: soft vertical gradient, 1dp rim light, no heavy shadows
 */

/** Draws the app canvas: deep base colour with two very soft accent auroras. */
@Composable
fun Modifier.noirBackdrop(glow: Color = N.accent, intensity: Float = .16f): Modifier {
    val bg = N.bg
    return drawBehind {
        drawRect(bg)
        val c1 = Offset(size.width * .86f, 0f)
        val r1 = size.width * 1.15f
        drawCircle(
            Brush.radialGradient(
                listOf(glow.copy(alpha = intensity), glow.copy(alpha = intensity * .32f), Color.Transparent),
                center = c1, radius = r1
            ),
            radius = r1, center = c1
        )
        val c2 = Offset(size.width * .04f, size.height * .32f)
        val r2 = size.width * .9f
        drawCircle(
            Brush.radialGradient(listOf(glow.copy(alpha = intensity * .24f), Color.Transparent), center = c2, radius = r2),
            radius = r2, center = c2
        )
    }
}

/** Glass panel surface: clipped gradient fill plus a soft top rim light. */
@Composable
fun Modifier.noirPanel(shape: Shape = RoundedCornerShape(24.dp), base: Color = N.panel, alpha: Float = 1f): Modifier {
    val top = lerp(base, Color.White, .075f).copy(alpha = alpha)
    val bottom = base.copy(alpha = alpha)
    return this.clip(shape)
        .background(Brush.verticalGradient(listOf(top, bottom)))
        .border(
            1.dp,
            Brush.verticalGradient(listOf(Color.White.copy(alpha = .12f * alpha), Color.White.copy(alpha = .035f * alpha))),
            shape
        )
}

/** Tiny uppercase label with wide tracking (Persian keeps its natural letter spacing via [ls]). */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = N.accent) {
    Text(
        t(text).uppercase(), color = color, fontSize = 10.5.sp, fontWeight = FontWeight.Bold,
        letterSpacing = ls(2.2f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier
    )
}

/** Large editorial headline with tight tracking. */
@Composable
fun DisplayTitle(text: String, modifier: Modifier = Modifier, size: TextUnit = 32.sp, color: Color = N.text) {
    Text(
        text, color = color, fontSize = size, fontWeight = FontWeight.ExtraBold,
        letterSpacing = ls(-.8f), lineHeight = size * 1.14f, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = modifier
    )
}

/** Soft round icon button used for bars, headers and toolbars. */
@Composable
fun NoirIconButton(
    icon: ImageVector, desc: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    size: Dp = 40.dp, iconSize: Dp = 20.dp, tint: Color = N.text, filled: Boolean = true
) {
    val shape = CircleShape
    val bg = if (filled) Modifier.background(N.panel2.copy(alpha = .62f)).border(1.dp, Color.White.copy(alpha = .09f), shape) else Modifier
    Box(modifier.size(size).clip(shape).then(bg).bounceClick(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, t(desc), tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Primary gradient pill / secondary glass pill. */
@Composable
fun PillButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    icon: ImageVector? = null, primary: Boolean = true, enabled: Boolean = true
) {
    val shape = RoundedCornerShape(50)
    val c = N
    val bg = if (primary) Modifier.background(Brush.horizontalGradient(listOf(c.accentSoft, c.accent)))
    else Modifier.background(c.panel2.copy(alpha = .66f)).border(1.dp, Color.White.copy(alpha = .12f), shape)
    val fg = if (primary) c.onAccent else c.text
    Row(
        modifier.clip(shape).then(bg).bounceClick(enabled = enabled, onClick = onClick).padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) { Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(7.dp)) }
        Text(t(text), color = fg, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** Compact inline shortcut for the Library rail: soft icon chip + label + count. */
@Composable
fun ShortcutItem(title: String, value: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = N
    Row(
        modifier.clip(RoundedCornerShape(18.dp)).bounceClick(onClick = onClick).padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(c.accent.copy(alpha = .15f)).border(1.dp, c.accent.copy(alpha = .20f), CircleShape),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = c.accent, modifier = Modifier.size(17.dp)) }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(t(title), color = c.muted, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(Lang.digits(value), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = ls(-.3f), maxLines = 1, modifier = Modifier.padding(top = 1.dp))
        }
    }
}

/** Thin vertical hairline separating rail shortcuts. */
@Composable
fun RailDivider() {
    Box(Modifier.width(1.dp).height(26.dp).background(Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(alpha = .10f), Color.Transparent))))
}

/** Compact horizontal shortcut: icon chip + label (+ optional count). Only the focal one is accent-filled. */
@Composable
fun QuickAction(title: String, subtitle: String?, icon: ImageVector, highlight: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val c = N
    val surface = if (highlight) Modifier.background(Brush.linearGradient(listOf(lerp(c.accent, Color.White, .08f), c.accent, lerp(c.accent, Color(0xFFFF4FD8), .34f))))
    else Modifier.noirPanel(shape)
    Row(
        modifier.clip(shape).then(surface).bounceClick(onClick = onClick).padding(horizontal = 11.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(if (highlight) Color.Black.copy(alpha = .2f) else c.accent.copy(alpha = .16f)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, tint = if (highlight) c.onAccent else c.accent, modifier = Modifier.size(19.dp)) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(t(title), color = if (highlight) c.onAccent else c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(Lang.digits(subtitle), color = if (highlight) c.onAccent.copy(alpha = .78f) else c.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** 1dp hairline divider that fades out at both ends. */
@Composable
fun NoirDivider(modifier: Modifier = Modifier, horizontalPadding: Dp = 16.dp) {
    Box(
        modifier.fillMaxWidth().padding(horizontal = horizontalPadding).height(1.dp)
            .background(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = .09f), Color.Transparent)))
    )
}
