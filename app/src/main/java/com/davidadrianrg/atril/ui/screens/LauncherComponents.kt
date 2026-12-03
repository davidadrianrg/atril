package com.davidadrianrg.atril.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.foundation.background
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import com.davidadrianrg.atril.ui.input.focusRing
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.focusable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.davidadrianrg.atril.core.i18n.tr
import com.davidadrianrg.atril.core.library.GameMetadataLine
import androidx.compose.ui.text.withStyle
import com.davidadrianrg.atril.core.playstats.GamePlayStats
import com.davidadrianrg.atril.core.playstats.PlayStats
import com.davidadrianrg.atril.core.playstats.PlayStatsLogic
import com.davidadrianrg.atril.core.playstats.PlayTimeFormat
import com.davidadrianrg.atril.ui.navigation.Screen
import com.davidadrianrg.atril.ui.theme.LocalLauncherColors
import com.davidadrianrg.atril.ui.viewmodel.ShelfItem
import java.io.File

// ── Paleta Warm Archive del launcher ────────────────────────────────
private fun argb(v: Long) = Color(v.toInt())
internal val LauncherBgTop: Color @Composable get() = argb(LocalLauncherColors.current.launcherBgTop)
internal val LauncherBgBottom: Color @Composable get() = argb(LocalLauncherColors.current.launcherBgBottom)
internal val LauncherCream: Color @Composable get() = MaterialTheme.colorScheme.onBackground
internal val LauncherAmber: Color @Composable get() = MaterialTheme.colorScheme.primary
internal val LauncherInk: Color @Composable get() = MaterialTheme.colorScheme.onPrimary
/** Texto sobre superficies que siempre son oscuras (arte, HUD, plástico). */
private val LauncherOnDark = Color(0xFFF2E6D2)
internal val LauncherPlastic: Color @Composable get() = MaterialTheme.colorScheme.surfaceContainerHigh
internal val LauncherPanel: Color @Composable get() = MaterialTheme.colorScheme.background.copy(alpha = 0.95f)

private val CardShape = RoundedCornerShape(18.dp)

/** Proporción de la carta (portada vertical). */
internal const val CARD_ASPECT = 0.70f

/**
 * El objeto del juego en el carrusel: carta por defecto o la imagen real del
 * medio físico. El cambio entre ambos se anima (fundido + escala).
 */
@Composable
internal fun LauncherGameObject(
    item: ShelfItem,
    favorite: Boolean,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
) {
    // Medio físico cacheado (File) o, si no lo está, la URL que da RomM.
    val physicalModel: Any? = if (item.showPhysical) {
        item.physicalMediaFile?.let { java.io.File(it) } ?: item.rom.physicalMediaUrl
    } else {
        null
    }
    AnimatedContent(
        targetState = physicalModel,
        transitionSpec = {
            (fadeIn(tween(320)) + scaleIn(tween(320), initialScale = 0.88f)) togetherWith
                (fadeOut(tween(200)) + scaleOut(tween(200), targetScale = 1.06f))
        },
        contentAlignment = Alignment.Center,
        label = "cardPhysical",
        modifier = modifier,
    ) { media ->
        if (media != null) {
            PhysicalMediaArt(media, item.rom.name, Modifier.fillMaxSize()) {
                // El favorito también se marca sobre el cartucho/disco.
                if (favorite) {
                    Box(Modifier.align(Alignment.TopStart).padding(8.dp)) {
                        FavoriteBadge()
                    }
                }
            }
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                GameCard(item, favorite, Modifier.fillMaxHeight(0.98f), emphasized = emphasized)
            }
        }
    }
}

/** Carta coleccionable: portada, plataforma, título e insignias. */
@Composable
internal fun GameCard(
    item: ShelfItem,
    favorite: Boolean,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
) {
    // El ancho de la carta sigue la proporción real de la carátula: así ninguna
    // portada atípica (cuadrada, apaisada) se recorta con un marco fijo.
    var coverRatio by remember(item.rom.id) { mutableStateOf<Float?>(null) }
    Box(
        modifier = modifier
            .aspectRatio(coverRatio ?: CARD_ASPECT)
            .shadow(
                if (emphasized) 30.dp else 22.dp,
                CardShape,
                ambientColor = LauncherAmber.copy(alpha = if (emphasized) 0.55f else 0.25f),
                spotColor = Color.Black,
            )
            .clip(CardShape)
            // Plástico y texto de la carta son fijos: la portada siempre es oscura,
            // también con temas claros.
            .background(Color(0xFF191611))
            .border(
                if (emphasized) 3.dp else 1.dp,
                Brush.verticalGradient(
                    listOf(
                        LauncherAmber.copy(alpha = if (emphasized) 1f else 0.55f),
                        LauncherAmber.copy(alpha = if (emphasized) 0.55f else 0.08f),
                    ),
                ),
                CardShape,
            ),
    ) {
        LauncherCoverArt(item, Modifier.fillMaxSize()) { ratio -> coverRatio = ratio }
        // Brillo superior, como el laminado de una carta.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.10f),
                        0.28f to Color.Transparent,
                    ),
                ),
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color(0xE80B0907), Color(0xF50B0907))),
                )
                .padding(start = 14.dp, end = 14.dp, top = 28.dp, bottom = 12.dp),
        ) {
            Text(
                item.platformLabel.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.4.sp,
                color = Color(0xFFE7B46A),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                item.rom.name,
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFFF2E6D2),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (item.discCount > 1) CardBadge(tr("launcher.badge.discs", item.discCount))
            if (item.isManualDownloaded) CardBadge(tr("launcher.badge.manual"), subtle = true)
            if (favorite) FavoriteBadge()
        }
    }
}

/**
 * Insignia de favorito de las tarjetas: la misma píldora que [CardBadge] con
 * una estrella delante. Solo se pinta si el agregado del grupo es favorito.
 */
@Composable
internal fun FavoriteBadge() {
    val popScale = remember { androidx.compose.animation.core.Animatable(0.72f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        popScale.animateTo(
            1f,
            androidx.compose.animation.core.spring(
                dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                stiffness = 900f,
            ),
        )
    }
    Row(
        modifier = Modifier
            .graphicsLayer { scaleX = popScale.value; scaleY = popScale.value }
            .clip(RoundedCornerShape(6.dp))
            .background(LauncherAmber)
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .semantics { contentDescription = tr("launcher.badge.favorite") },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.Star,
            contentDescription = null,
            tint = LauncherInk,
            modifier = Modifier.size(11.dp),
        )
        Spacer(Modifier.width(3.dp))
        Text(
            tr("launcher.badge.favorite"),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = LauncherInk,
        )
    }
}

/**
 * Estrella de favorito de los detalles: rellena cuando el grupo es favorito y
 * en contorno cuando no. El texto accesible dice la acción que hará.
 */
@Composable
internal fun FavoriteStar(favorite: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            if (favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
            contentDescription = tr(if (favorite) "game.favorite.remove" else "game.favorite.add"),
            tint = if (favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Filas «Última partida» y «Tiempo jugado» de los detalles de juego, con el
 * formato compartido de [PlayTimeFormat] y el mismo estilo que el resto de
 * metadatos.
 */
@Composable
internal fun GameStatsRows(stats: GamePlayStats) {
    GameStatRow(
        tr("game.info.last_played"),
        PlayTimeFormat.relativeDate(stats.lastPlayedAt, System.currentTimeMillis()),
    )
    GameStatRow(
        tr("game.info.play_time"),
        if (stats.totalPlayedMs > 0L) PlayTimeFormat.duration(stats.totalPlayedMs) else tr("game.info.no_time"),
    )
}

@Composable
private fun GameStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Composable
private fun CardBadge(text: String, subtle: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = if (subtle) LauncherOnDark else LauncherInk,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (subtle) Color(0xCC0B0907) else LauncherAmber)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

/**
 * Fila compacta «Seguir jugando»: los últimos juegos jugados con carátula,
 * nombre y tiempo jugado. No es un segundo carrusel (sin pager ni centrado
 * automático): es una tira secundaria desplazable que se oculta sin datos.
 */
@Composable
internal fun ContinuePlayingRow(
    games: List<ShelfItem>,
    playStats: Map<Int, PlayStats>,
    onSelect: (ShelfItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (games.isEmpty()) return
    BoxWithConstraints(modifier.fillMaxWidth()) {
    // En horizontal la fila tenía cartas de 76 dp y se veían diminutas.
    val cardWidth = when {
        maxWidth > 600.dp -> 120.dp
        maxWidth > 420.dp -> 96.dp
        else -> 84.dp
    }
    Column(Modifier.fillMaxWidth()) {
        Text(
            tr("play.continue.title"),
            style = MaterialTheme.typography.labelLarge,
            color = LauncherCream.copy(alpha = 0.72f),
            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 6.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(games, key = { it.rom.id }) { item ->
                val played = PlayTimeFormat.duration(
                    PlayStatsLogic.aggregate(item.groupRomIds + item.rom.id, playStats).totalPlayedMs,
                )
                ContinuePlayingCard(item = item, played = played, width = cardWidth, onClick = { onSelect(item) })
            }
        }
    }
    }
}

/** Mini-carta de «Seguir jugando»: carátula, nombre y tiempo jugado. */
@Composable
private fun ContinuePlayingCard(item: ShelfItem, played: String, width: Dp, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(width)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClickLabel = tr("launcher.play"), onClick = onClick)
            .semantics { contentDescription = tr("play.continue.item", item.rom.name, played) }
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LauncherCoverArt(
            item,
            Modifier.fillMaxWidth().aspectRatio(CARD_ASPECT).clip(RoundedCornerShape(6.dp)),
        )
        Spacer(Modifier.height(5.dp))
        Text(
            item.rom.name,
            style = MaterialTheme.typography.labelSmall,
            color = LauncherCream,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            played,
            style = MaterialTheme.typography.labelSmall,
            color = LauncherCream.copy(alpha = 0.55f),
            maxLines = 1,
        )
    }
}

@Composable
internal fun LauncherCoverArt(
    item: ShelfItem,
    modifier: Modifier = Modifier,
    onImageRatio: ((Float) -> Unit)? = null,
) {
    val cover = item.rom.coverUrlLarge ?: item.rom.coverUrlSmall
    if (cover != null) {
        AsyncImage(
            model = cover,
            contentDescription = item.rom.name,
            contentScale = ContentScale.Fit,
            onSuccess = { state ->
                val size = state.painter.intrinsicSize
                if (size.width > 0f && size.height > 0f) {
                    // Acotado para que una carátula extrema no rompa el carrusel.
                    onImageRatio?.invoke((size.width / size.height).coerceIn(0.55f, 1.45f))
                }
            },
            modifier = modifier,
        )
    } else {
        Box(modifier.background(Color(0xFF1A1610)), contentAlignment = Alignment.Center) {
            Text(
                item.rom.name,
                style = MaterialTheme.typography.titleMedium,
                color = LauncherOnDark,
                textAlign = TextAlign.Center,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

/** La imagen real del medio físico, con halo cálido y sombra de suelo. */
@Composable
internal fun PhysicalMediaArt(
    media: Any,
    name: String,
    modifier: Modifier = Modifier,
    badge: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null,
) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        // El cartucho se dibuja con Fit: el hueco real es menor que la caja.
        // La insignia se coloca sobre ese hueco, no sobre el contenedor.
        var ratio by remember(media) { mutableStateOf(1f) }
        Box(
            Modifier
                .fillMaxSize(0.95f)
                .background(Brush.radialGradient(listOf(LauncherAmber.copy(alpha = 0.18f), Color.Transparent))),
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.66f)
                .height(26.dp)
                .drawBehind {
                    drawOval(
                        brush = Brush.radialGradient(
                            listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent),
                            center = Offset(size.width / 2, size.height / 2),
                            radius = size.width / 2,
                        ),
                        topLeft = Offset.Zero,
                        size = Size(size.width, size.height),
                    )
                },
        )
        val topPad = 6.dp
        val bottomPad = 16.dp
        val availableH = (maxHeight - topPad - bottomPad).coerceAtLeast(1.dp)
        val fitW = minOf(maxWidth, availableH * ratio)
        val fitH = fitW / ratio
        Box(Modifier.size(fitW, fitH)) {
            AsyncImage(
                model = media,
                contentDescription = tr("launcher.display.physical") + ": " + name,
                contentScale = ContentScale.Fit,
                onSuccess = { state ->
                    val size = state.painter.intrinsicSize
                    if (size.isSpecified && size.height > 0f) ratio = size.width / size.height
                },
                modifier = Modifier.fillMaxSize(),
            )
            badge?.invoke(this)
        }
    }
}

/**
 * Pie del launcher: título, metadatos, última partida y acciones Jugar / Detalles.
 *
 * [meta] es la línea principal (año, géneros, plataforma y nota) y se pinta en
 * labelMedium; [secondaryMeta] es la línea secundaria opcional (tamaño, discos,
 * emulador, avisos) y se pinta más pequeña para no competir con la principal.
 */
@Composable
internal fun LauncherCaption(
    item: ShelfItem,
    meta: List<String>,
    lastPlayed: String?,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
    playBusy: Boolean,
    secondaryMeta: List<String> = emptyList(),
    modifier: Modifier = Modifier,
    alignStart: Boolean = false,
    showActions: Boolean = true,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignStart) Alignment.Start else Alignment.CenterHorizontally,
    ) {
        Text(
            item.rom.name,
            style = MaterialTheme.typography.headlineMedium,
            color = LauncherCream,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (alignStart) TextAlign.Start else TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        if (meta.isNotEmpty()) {
            Text(
                meta.joinToString(GameMetadataLine.SEPARATOR),
                style = MaterialTheme.typography.labelMedium,
                color = LauncherCream.copy(alpha = 0.62f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (alignStart) TextAlign.Start else TextAlign.Center,
            )
        }
        if (secondaryMeta.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                secondaryMeta.joinToString(GameMetadataLine.SEPARATOR),
                style = MaterialTheme.typography.labelSmall,
                color = LauncherCream.copy(alpha = 0.5f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (alignStart) TextAlign.Start else TextAlign.Center,
            )
        }
        if (lastPlayed != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                tr("game.info.last_played") + GameMetadataLine.SEPARATOR + lastPlayed,
                style = MaterialTheme.typography.labelMedium,
                color = LauncherCream.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = if (alignStart) TextAlign.Start else TextAlign.Center,
            )
        }
        // Un juego manual sin ruta sigue siendo lanzable: la app buscará el
        // fichero al pulsar Jugar (resolución perezosa).
        val canAttemptLaunch = item.launchable || item.isManualDownloaded
        if (!canAttemptLaunch) {
            Spacer(Modifier.height(4.dp))
            Text(
                tr(if (item.isLocalSource) "local.file_missing" else "launcher.not_launchable"),
                style = MaterialTheme.typography.labelSmall,
                color = LauncherAmber.copy(alpha = 0.8f),
            )
        }
        if (showActions) {
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            PlayPill(enabledLook = canAttemptLaunch && !playBusy, onClick = onPlay)
            Row(
                Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .border(1.dp, LauncherCream.copy(alpha = 0.22f), RoundedCornerShape(50))
                    .clickable(role = Role.Button, onClick = onDetails)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Info, contentDescription = null, tint = LauncherCream, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr("launcher.details"), style = MaterialTheme.typography.labelLarge, color = LauncherCream)
            }
        }
        }
    }
}

/**
 * Línea de información en horizontal (UX1): «título · metadatos · última
 * partida» en una sola fila, a la izquierda de la leyenda del mando. El
 * título va más marcado; el resto atenuado y se recorta con elipsis.
 */
@Composable
internal fun LauncherInfoStrip(
    title: String,
    metadata: String?,
    lastPlayed: String?,
    modifier: Modifier = Modifier,
) {
    val rest = com.davidadrianrg.atril.core.library.LauncherInfoLine.parts(title, metadata, lastPlayed).drop(1)
    val text = androidx.compose.ui.text.buildAnnotatedString {
        withStyle(androidx.compose.ui.text.SpanStyle(color = LauncherCream, fontWeight = FontWeight.SemiBold)) {
            append(title.trim())
        }
        if (rest.isNotEmpty()) {
            withStyle(androidx.compose.ui.text.SpanStyle(color = LauncherCream.copy(alpha = 0.62f))) {
                append(GameMetadataLine.SEPARATOR)
                append(rest.joinToString(GameMetadataLine.SEPARATOR))
            }
        }
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/**
 * Botón Jugar. Nunca está "muerto": si el juego no se puede lanzar se ve
 * atenuado pero al tocarlo explica por qué.
 */
@Composable
private fun PlayPill(enabledLook: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .heightIn(min = 48.dp)
            .shadow(if (enabledLook) 10.dp else 0.dp, RoundedCornerShape(50), spotColor = LauncherAmber)
            .clip(RoundedCornerShape(50))
            .background(if (enabledLook) LauncherAmber else LauncherAmber.copy(alpha = 0.32f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 18.dp, end = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = LauncherInk)
        Spacer(Modifier.width(6.dp))
        Text(
            tr("launcher.play"),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = LauncherInk,
        )
    }
}

/**
 * Leyenda contextual de botones del mando (solo Android, pantalla Play).
 *
 * Translúcida y NO interactiva: no lleva clickable ni pointerInput, así que no
 * intercepta toques ni compite con el carrusel. Se pinta por debajo del snackbar
 * y de los overlays (van después en el orden de hijos del Box raíz).
 */
@Composable
internal fun PadLegendBar(
    modifier: Modifier = Modifier,
    onPlay: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    onFavorite: (() -> Unit)? = null,
    onDetails: (() -> Unit)? = null,
    onSearch: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .clip(RoundedCornerShape(50))
            // La barra sigue al tema: clara en Crimson Light, oscura en el resto.
            .background(scheme.surfaceContainerHigh.copy(alpha = 0.95f))
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PadLegendChip("A", tr("pad.legend.play"), onPlay)
        PadLegendChip("B", tr("pad.legend.back"), onBack)
        PadLegendChip("X", tr("pad.legend.favorite"), onFavorite)
        PadLegendChip("Y", tr("pad.legend.details"), onDetails)
        PadLegendChip("Start", tr("pad.legend.search"), onSearch)
        PadLegendChip("Select", tr("pad.legend.menu"), onMenu)
    }
}

/** Glifo del botón (A/B/X/Y) seguido de la acción que hace en esta pantalla. */
@Composable
private fun PadLegendChip(glyph: String, label: String, onClick: (() -> Unit)? = null) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed) 0.90f else 1f, label = "padChipScale")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = if (onClick != null) {
            Modifier
                .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
                .clip(RoundedCornerShape(50))
                .background(if (pressed) scheme.primary.copy(alpha = 0.14f) else androidx.compose.ui.graphics.Color.Transparent)
                .clickable(
                    interactionSource = interaction,
                    indication = ripple(),
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(horizontal = 4.dp, vertical = 2.dp)
        } else {
            Modifier
        },
    ) {
        Box(
            Modifier
                .heightIn(min = 18.dp)
                .widthIn(min = 18.dp)
                .clip(CircleShape)
                .background(scheme.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                glyph,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = scheme.primary,
            )
        }
        Spacer(Modifier.width(5.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = scheme.primary,
            maxLines = 1,
        )
    }
}

/** Píldora de filtro de plataforma (sustituye al FilterChip de Material). */
@Composable
internal fun LauncherPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .heightIn(min = 44.dp)
            .semantics { this.selected = selected }
            .clip(RoundedCornerShape(50))
            .background(if (selected) LauncherAmber else Color(0x22F2E6D2))
            .border(1.dp, if (selected) Color.Transparent else LauncherCream.copy(alpha = 0.14f), RoundedCornerShape(50))
            .focusRing(RoundedCornerShape(50))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) LauncherInk else LauncherCream.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Menú overlay del launcher: sustituye al rail / barra inferior permanentes.
 * En horizontal entra por la izquierda; en vertical sube desde abajo (al
 * alcance del pulgar). Se cierra tocando fuera, con el botón o con Atrás.
 */
/** Entrada del menú overlay: pantalla + grupo + descripción. */
data class MenuEntry(
    val screen: com.davidadrianrg.atril.ui.navigation.Screen,
    val group: String,
    val desc: String,
)

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun LauncherMenuOverlay(
    visible: Boolean,
    items: List<Screen>,
    landscape: Boolean,
    onNavigate: (Screen) -> Unit,
    onDismiss: () -> Unit,
    currentRoute: String? = null,
    /** Lista agrupada completa; si es null se usa [items] plano (legacy). */
    entries: List<MenuEntry>? = null,
) {
    val grouped = entries ?: items.map { MenuEntry(it, "MENÚ", "") }
    // Hub (mock v2): seis tarjetas principales + fila de sistema. Nada de
    // listas largas: navegación en 2D con el D-pad.
    val primary = grouped.filter {
        it.screen != Screen.Config && it.screen != Screen.Sync
    }.take(6)
    val system = grouped.filter {
        it.screen == Screen.Config || it.screen == Screen.Sync
    }
    val cols = if (landscape) 3 else 2
    val primaryRows = primary.chunked(cols)
    val rows: List<List<MenuEntry>> = primaryRows + listOfNotNull(system.takeIf { it.isNotEmpty() })
    // Índice plano en orden fila a fila para el foco del mando.
    val cells: List<MenuEntry> = rows.flatten()
    var focusedIndex by remember { mutableStateOf(-1) }
    val visibleNow = androidx.compose.runtime.rememberUpdatedState(visible)
    val cellsNow = androidx.compose.runtime.rememberUpdatedState(cells)
    val rowsNow = androidx.compose.runtime.rememberUpdatedState(rows)
    val navigateNow = androidx.compose.runtime.rememberUpdatedState(onNavigate)

    fun rowOf(index: Int): Int {
        var acc = 0
        rowsNow.value.forEachIndexed { r, row ->
            if (index < acc + row.size) return r
            acc += row.size
        }
        return rowsNow.value.lastIndex.coerceAtLeast(0)
    }
    fun colOf(index: Int): Int {
        var acc = 0
        rowsNow.value.forEach { row ->
            if (index < acc + row.size) return index - acc
            acc += row.size
        }
        return 0
    }
    fun indexAt(row: Int, col: Int): Int {
        val rs = rowsNow.value
        if (rs.isEmpty()) return 0
        val r = row.coerceIn(0, rs.lastIndex)
        var acc = 0
        for (i in 0 until r) acc += rs[i].size
        val c = col.coerceIn(0, rs[r].lastIndex)
        return acc + c
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.davidadrianrg.atril.ui.input.PadEvents.menuNav.collect { action ->
            if (!visibleNow.value) return@collect
            val last = cellsNow.value.lastIndex
            if (last < 0) return@collect
            val idx = focusedIndex.coerceIn(0, last)
            when (action) {
                com.davidadrianrg.atril.core.input.PadAction.LEFT -> {
                    val row = rowOf(idx)
                    val col = colOf(idx)
                    val rowSize = rowsNow.value.getOrNull(row)?.size ?: 1
                    focusedIndex = indexAt(row, (col - 1 + rowSize) % rowSize)
                }
                com.davidadrianrg.atril.core.input.PadAction.RIGHT -> {
                    val row = rowOf(idx)
                    val col = colOf(idx)
                    val rowSize = rowsNow.value.getOrNull(row)?.size ?: 1
                    focusedIndex = indexAt(row, (col + 1) % rowSize)
                }
                com.davidadrianrg.atril.core.input.PadAction.UP ->
                    focusedIndex = indexAt(rowOf(idx) - 1, colOf(idx))
                com.davidadrianrg.atril.core.input.PadAction.DOWN ->
                    focusedIndex = indexAt(rowOf(idx) + 1, colOf(idx))
                com.davidadrianrg.atril.core.input.PadAction.SELECT ->
                    cellsNow.value.getOrNull(idx)?.let { navigateNow.value(it.screen) }
                else -> Unit
            }
        }
    }
    androidx.compose.runtime.LaunchedEffect(visible) {
        focusedIndex = if (visible) {
            cells.indexOfFirst { it.screen.route == currentRoute }.takeIf { it >= 0 } ?: 0
        } else -1
    }

    // Scrim + panel a pantalla completa: el hub sustituye al menú lateral.
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(160)),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = tr("launcher.menu.close"),
                    onClick = onDismiss,
                ),
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = if (landscape) 40.dp else 20.dp, vertical = 20.dp),
            ) {
                // Cabecera
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppMark()
                    Spacer(Modifier.width(10.dp))
                    Text("Atril", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = tr("launcher.menu.close"), tint = MaterialTheme.colorScheme.onBackground)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    tr("launcher.hub.title"),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(if (landscape) 14.dp else 10.dp))
                // Rejilla principal (fila a fila) + fila de sistema.
                androidx.compose.foundation.layout.Column(
                    Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    primaryRows.forEachIndexed { r, row ->
                        Row(
                            Modifier.fillMaxWidth().weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            row.forEachIndexed { c, entry ->
                                val index = rows.take(r).sumOf { it.size } + c
                                HubTile(
                                    entry = entry,
                                    focused = visible && index == focusedIndex,
                                    selected = entry.screen.route == currentRoute,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onClick = { onNavigate(entry.screen) },
                                )
                            }
                        }
                    }
                    if (system.isNotEmpty()) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            system.forEachIndexed { c, entry ->
                                val base = primaryRows.sumOf { it.size }
                                val index = base + c
                                HubSystemCard(
                                    entry = entry,
                                    focused = visible && index == focusedIndex,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onNavigate(entry.screen) },
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    tr("launcher.hub.hint"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                )
            }
        }
    }
}

/** Tarjeta grande del hub del menú. */
@Composable
private fun HubTile(
    entry: MenuEntry,
    focused: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = when {
                    focused -> LauncherAmber
                    selected -> LauncherAmber.copy(alpha = 0.55f)
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                },
                shape = shape,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(LauncherAmber.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                entry.screen.icon,
                contentDescription = null,
                tint = LauncherAmber,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                entry.screen.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            if (entry.desc.isNotBlank()) {
                Text(
                    entry.desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Tarjeta ancha de sistema (Ajustes / Sincronización). */
@Composable
private fun HubSystemCard(
    entry: MenuEntry,
    focused: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) LauncherAmber else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = shape,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(LauncherAmber.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(entry.screen.icon, contentDescription = null, tint = LauncherAmber, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(entry.screen.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            if (entry.desc.isNotBlank()) {
                Text(
                    entry.desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Marca de la app ("ATRIL") en versalitas ámbar. */
@Composable
internal fun AppMark() {
    Text(
        "ATRIL",
        style = MaterialTheme.typography.labelSmall,
        letterSpacing = 2.4.sp,
        fontWeight = FontWeight.SemiBold,
        color = LauncherAmber,
    )
}

/**
 * Animación de inserción: el medio físico baja en vertical (sin giros) hacia una
 * consola en el borde inferior y se hunde en su ranura; la ranura se ilumina y se
 * lanza el juego. [progress] va de 0 a 1 y lo controla quien lanza (cancelable).
 */
@Composable
internal fun InsertionOverlay(
    title: String,
    isOptical: Boolean,
    model: Any?,
    /**
     * Lambda, no valor: así el progreso se lee aquí y cada frame recompone solo
     * el overlay, no la pantalla entera que lo contiene (Play son ~900 líneas).
     */
    progress: () -> Float,
    onCancel: () -> Unit,
) {
    val pose = com.davidadrianrg.atril.core.launch.InsertionMotion.pose(progress())
    val appear = pose.appear
    val glow = (pose.glow + 0.5f * pose.impact).coerceAtMost(1f)

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF050507).copy(alpha = 0.94f * appear))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = tr("common.cancel"),
                onClick = onCancel,
            )
            .semantics { contentDescription = tr("launcher.inserting", title) },
    ) {
        val mediaSize = minOf(maxWidth, maxHeight) * 0.40f
        val consoleH = maxHeight * 0.17f
        val slotWidth = mediaSize * if (isOptical) 1.02f else 0.94f

        Column(
            Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 16.dp)
                .graphicsLayer { alpha = appear },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                tr("launcher.inserting", title),
                style = MaterialTheme.typography.titleLarge,
                color = LauncherCream,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 32.dp),
            )
            Text(
                tr("launcher.cancel_hint"),
                style = MaterialTheme.typography.labelMedium,
                color = LauncherCream.copy(alpha = 0.5f),
            )
        }

        // Sombra del medio sobre la consola: crece al acercarse y desaparece al hundirse.
        // Va antes del medio para quedar DEBAJO de él (no oscurecer su borde inferior).
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .offset(y = -(consoleH) + 2.dp)
                .size(width = slotWidth * pose.shadowScale, height = 14.dp)
                .graphicsLayer { alpha = pose.shadowAlpha }
                .background(
                    androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color.Black, Color.Transparent)),
                    RoundedCornerShape(50),
                ),
        )

        // Medio: baja en vertical y se hunde en la ranura (la consola lo tapa).
        AsyncImage(
            model = model,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(mediaSize)
                .graphicsLayer {
                    val h = mediaSize.toPx()
                    val startBottom = maxHeight.toPx() * 0.60f
                    val rest = maxHeight.toPx() - consoleH.toPx() + 4.dp.toPx() // borde de la ranura
                    val bottom = startBottom + (rest - startBottom) * pose.drop + h * 0.78f * pose.seat
                    translationY = bottom - h
                    scaleX = pose.scale
                    scaleY = pose.scale
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                    alpha = appear
                },
        )

        SlotConsole(
            slotWidth = slotWidth,
            glow = glow,
            impact = pose.impact,
            accent = LauncherAmber,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .height(consoleH)
                .graphicsLayer { translationY = (1f - pose.console) * consoleH.toPx() },
        )
    }
}

/**
 * Consola oscura del borde inferior con la ranura: bisel metálico, raíles
 * laterales, sombra interior y un LED que se ilumina al encajar. Se dibuja
 * por ENCIMA del medio, así el cartucho se hunde «dentro» de la ranura.
 */
@Composable
private fun SlotConsole(
    slotWidth: androidx.compose.ui.unit.Dp,
    glow: Float,
    impact: Float,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val g = glow.coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .graphicsLayer { translationY = impact * 2.5f * density }
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color(0xFF2A2A2C), Color(0xFF161617), Color(0xFF0C0C0D)),
                ),
            ),
    ) {
        // Filo metálico del borde superior de la consola.
        Box(
            Modifier.fillMaxWidth().height(2.dp).background(
                androidx.compose.ui.graphics.Brush.horizontalGradient(
                    listOf(Color(0xFF3A3A3D), Color(0xFF8E8E93), Color(0xFF3A3A3D)),
                ),
            ),
        )
        // Boca de la ranura (hueco oscuro con sombra interior).
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 2.dp)
                .size(width = slotWidth, height = 18.dp)
                .shadow((2 + 14 * g).dp, RoundedCornerShape(bottomStart = 9.dp, bottomEnd = 9.dp), spotColor = accent, ambientColor = accent)
                .clip(RoundedCornerShape(bottomStart = 9.dp, bottomEnd = 9.dp))
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(Color.Black, Color(0xFF050505), Color(0xFF1B1B1D)),
                    ),
                )
                .border(
                    1.dp,
                    accent.copy(alpha = 0.18f + 0.7f * g),
                    RoundedCornerShape(bottomStart = 9.dp, bottomEnd = 9.dp),
                ),
        )
        // Raíles laterales de la ranura.
        listOf(-1, 1).forEach { side ->
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(x = (slotWidth / 2 + 6.dp) * side, y = 4.dp)
                    .size(width = 4.dp, height = 12.dp)
                    .background(Color(0xFF5A5A5F), RoundedCornerShape(2.dp)),
            )
        }
        // LED central.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = 24.dp)
                .size(7.dp)
                .shadow((1 + 10 * g).dp, androidx.compose.foundation.shape.CircleShape, spotColor = accent, ambientColor = accent)
                .background(
                    androidx.compose.ui.graphics.lerp(Color(0xFF3A2A12), accent, g),
                    androidx.compose.foundation.shape.CircleShape,
                ),
        )
    }
}


/** Qué se está insertando (título, imagen —fichero de medio físico o URL de carátula— y tipo). */
internal data class InsertionSpec(val title: String, val model: Any?, val isOptical: Boolean)

/**
 * Secuencia única para jugar desde cualquier pantalla: preparar → overlay de inserción
 * (~1,3 s, sin adelantar) → lanzar. El overlay se mantiene hasta que el intent de
 * lanzamiento se haya enviado y siempre se cierra (también si falla o se cancela).
 */
@androidx.compose.runtime.Stable
internal class InsertionState {
    var active by androidx.compose.runtime.mutableStateOf<InsertionSpec?>(null)
        private set
    val progress = androidx.compose.animation.core.Animatable(0f)

    /** Devuelve el mensaje de error del lanzamiento (null si fue bien). */
    suspend fun run(spec: InsertionSpec, launch: suspend () -> String?): String? {
        active = spec
        progress.snapTo(0f)
        try {
            progress.animateTo(
                1f,
                androidx.compose.animation.core.tween(
                    com.davidadrianrg.atril.core.launch.InsertionMotion.DURATION_MS,
                    easing = androidx.compose.animation.core.LinearEasing,
                ),
            )
            return launch()
        } finally {
            active = null
            progress.snapTo(0f)
        }
    }
}

/** Overlay a pantalla completa en una ventana propia: queda por encima de hojas/diálogos. */
@Composable
internal fun InsertionDialogLayer(state: InsertionState, onCancel: () -> Unit) {
    val spec = state.active ?: return
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onCancel,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = false,
        ),
    ) {
        InsertionOverlay(spec.title, spec.isOptical, spec.model, { state.progress.value }, onCancel)
    }
}
