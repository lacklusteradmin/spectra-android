package com.precipite.spectra.components

import android.content.Context
import android.graphics.Picture
import androidx.collection.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.caverock.androidsvg.SVG

/**
 * What a badge stands for, which sets its shape and the icon library it draws
 * from: [COIN] a coin or token on a disc, from `assets/crypto/`; [CHAIN] a
 * chain, or a wallet by its chain, on a rounded square, from `assets/chain/`,
 * so a chain is not drawn like its native coin.
 */
enum class BadgeKind(val library: String) { COIN("crypto"), CHAIN("chain") }

/**
 * Core's icon libraries, shipped as the SVGs in `assets/crypto/` and
 * `assets/chain/` that `scripts/export-android-icons.sh` syncs. An artwork
 * name is a file name without its extension. Parsed once per artwork and kept
 * as a [Picture].
 */
object CryptoArtwork {
    private val cache = LruCache<String, Picture>(64)
    private val names = mutableMapOf<String, Set<String>>()

    /** Whether [library] has `name`. */
    fun exists(context: Context, library: String, name: String): Boolean {
        if (name.isEmpty()) return false
        val known = names.getOrPut(library) {
            context.assets.list(library)?.map { it.removeSuffix(".svg") }?.toSet() ?: emptySet()
        }
        return name in known
    }

    /** The artwork drawn at its own 64×64 size, or `null` when there is none. */
    fun picture(context: Context, library: String, name: String): Picture? {
        if (!exists(context, library, name)) return null
        val key = "$library/$name"
        cache[key]?.let { return it }
        val picture = runCatching {
            context.assets.open("$key.svg").use { SVG.getFromInputStream(it) }.renderToPicture(64, 64)
        }.getOrNull() ?: return null
        cache.put(key, picture)
        return picture
    }
}

/**
 * Coin, token, chain or wallet badge: the bundled artwork when there is one,
 * otherwise [kind]'s shape in [color] with the first letter of [fallbackText].
 */
@Composable
fun CoinBadge(
    artworkName: String?,
    fallbackText: String,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    kind: BadgeKind = BadgeKind.COIN,
) {
    val context = LocalContext.current
    val picture = remember(artworkName, kind) { artworkName?.let { CryptoArtwork.picture(context, kind.library, it) } }
    // The chain artwork's own tile has a corner of 0.225 of the side.
    val shape = when (kind) {
        BadgeKind.COIN -> CircleShape
        BadgeKind.CHAIN -> RoundedCornerShape(size * 0.225f)
    }
    val shadowed = modifier
        .size(size)
        .shadow(elevation = 3.dp, shape = shape, ambientColor = color.copy(alpha = 0.18f), spotColor = color.copy(alpha = 0.18f))
    val edge = MaterialTheme.colorScheme.onSurface.copy(alpha = SpectraLayout.BADGE_EDGE_ALPHA)
    if (picture != null) {
        Canvas(modifier = shadowed) {
            drawIntoCanvas { canvas ->
                val scale = this.size.minDimension / 64f
                canvas.nativeCanvas.save()
                canvas.nativeCanvas.scale(scale, scale)
                canvas.nativeCanvas.drawPicture(picture)
                canvas.nativeCanvas.restore()
            }
            drawBadgeEdge(kind, edge, SpectraLayout.badgeEdgeWidth.toPx())
        }
    } else {
        val letter = fallbackText.firstOrNull()?.uppercase() ?: "?"
        Box(
            modifier = shadowed
                .clip(shape)
                .background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.75f))))
                .border(SpectraLayout.badgeEdgeWidth, edge, shape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                letter,
                color = Color.White,
                style = TextStyle(fontSize = (size.value * 0.5f).sp, fontWeight = FontWeight.SemiBold),
            )
        }
    }
}

/**
 * The chain icons' tile in their 64-unit space: the first path of every icon
 * in spectra's `icons/chain/`, SwiftUI's continuous rounded square with a
 * corner of 0.225 of the side. It changes with that tile.
 */
private const val CHAIN_TILE =
    "M64 32v9.987c0 6.339 0 9.508-1.079 12.919-1.355 3.725-4.29 6.66-8.015 8.015C51.495 64 48.326 64 41.987 64H22.013" +
        "c-6.339 0-9.508 0-12.919-1.079-3.725-1.355-6.66-4.29-8.015-8.015C0 51.495 0 48.326 0 41.987V22.013" +
        "c0-6.339 0-9.508 1.079-12.919 1.355-3.725 4.29-6.66 8.015-8.015C12.505 0 15.674 0 22.013 0h19.974" +
        "c6.339 0 9.508 0 12.919 1.079 3.725 1.355 6.66 4.29 8.015 8.015C64 12.505 64 15.674 64 22.013Z"
private val chainTile: Path = PathParser().parsePathString(CHAIN_TILE).toPath()

/**
 * A hairline of [width] px inside the badge's own disc or tile, so a white or
 * near-black badge keeps its edge on a light or a dark page.
 */
private fun DrawScope.drawBadgeEdge(kind: BadgeKind, color: Color, width: Float) {
    val half = size.minDimension / 2
    when (kind) {
        BadgeKind.COIN -> drawCircle(color, radius = half - width / 2, style = Stroke(width))
        BadgeKind.CHAIN -> {
            val unit = size.minDimension / 64f * ((half - width / 2) / half)
            withTransform({
                translate(left = center.x, top = center.y)
                scale(unit, unit, pivot = Offset.Zero)
                translate(left = -32f, top = -32f)
            }) { drawPath(chainTile, color, style = Stroke(width / unit)) }
        }
    }
}

/**
 * The app icon's five bars in a square of side [size]. The geometry and the
 * palette are those of spectra's `icons/appicon/` and the launcher
 * icon, and change with them. [tint] draws every bar in one colour.
 */
@Composable
fun SpectraMark(size: Dp, modifier: Modifier = Modifier, tint: Color? = null) {
    Canvas(modifier = modifier.size(size)) {
        val unit = this.size.width / 600f
        BARS.forEachIndexed { index, (x, width) ->
            drawRect(
                color = tint ?: PALETTE[index],
                topLeft = Offset(x * unit, 0f),
                size = Size(width * unit, this.size.height),
            )
        }
    }
}

/** The app icon as a view: its bars on the icon's black tile. */
@Composable
fun SpectraLogo(modifier: Modifier = Modifier, size: Dp = 78.dp) {
    val tile = RoundedCornerShape(size * 0.225f)
    Box(
        modifier = modifier
            .size(size)
            .shadow(16.dp, tile)
            .background(Color.Black, tile)
            .border(1.dp, Color.White.copy(alpha = 0.16f), tile),
        contentAlignment = Alignment.Center,
    ) {
        SpectraMark(size = size * 600f / 1024f)
    }
}

/** Each bar's leading edge and width, in 600ths of the side. */
private val BARS = listOf(0f to 185f, 256f to 115f, 415f to 71f, 512f to 44f, 573f to 27f)

// design-tokens: artwork
private val PALETTE = listOf(
    Color(0xFFFF8000),
    Color(0xFFFF0066),
    Color(0xFF8000FF),
    Color(0xFF0066FF),
    Color(0xFF00E0FF),
)
