package com.davidadrianrg.atril.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.davidadrianrg.atril.ui.components.Panel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoSizeSelectLarge
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.davidadrianrg.atril.core.i18n.tr
import com.davidadrianrg.atril.core.localgames.LocalDiscChoice
import com.davidadrianrg.atril.core.localgames.LocalDiscGroup
import com.davidadrianrg.atril.core.localgames.LocalGameNames
import com.davidadrianrg.atril.core.localgames.ScrapeStatus
import com.davidadrianrg.atril.core.playstats.GamePlayStats
import com.davidadrianrg.atril.ui.viewmodel.ShelfItem

/** Alta de un juego local: título (editable) + plataforma tras elegir el fichero. */
@Composable
internal fun AddLocalGameDialog(
    path: String,
    platforms: List<Pair<String, String>>,
    initialSlug: String?,
    onConfirm: (title: String, platformSlug: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember(path) { mutableStateOf(LocalGameNames.titleFromFileName(path)) }
    var slug by remember(path) { mutableStateOf(initialSlug ?: platforms.firstOrNull()?.first) }
    var open by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("local.add.title")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    tr("local.path", path.substringAfterLast('/')),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(tr("local.add.name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(tr("local.add.platform"), style = MaterialTheme.typography.labelLarge)
                Column {
                    OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            platforms.firstOrNull { it.first == slug }?.second ?: tr("local.add.platform_hint"),
                            modifier = Modifier.weight(1f),
                        )
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        platforms.forEach { (s, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { slug = s; open = false })
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = slug != null, onClick = { onConfirm(title, slug!!) }) { Text(tr("local.add.confirm")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("common.cancel")) } },
    )
}

/**
 * Detalle de un juego local. Deja claro que NO es de RomM, y ofrece lo que sí
 * tiene sentido: jugar, renombrar, buscar/elegir carátula y quitarlo de Play.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LocalGameSheet(
    item: ShelfItem,
    scraping: Boolean,
    stats: GamePlayStats = GamePlayStats(listOf(item.rom.id), favorite = false, lastPlayedAt = null, totalPlayedMs = 0L),
    onToggleFavorite: () -> Unit = {},
    onPlay: () -> Unit,
    onRename: (String) -> Unit,
    onRetryScrape: () -> Unit,
    onPickCover: () -> Unit,
    /** Selector con previsualización (carátulas y fondos). */
    onPickMedia: () -> Unit = {},
    onRemove: () -> Unit,
    onClose: () -> Unit,
    onSelectDisc: (String) -> Unit = {},
) {
    val game = item.localGame ?: return
    var showRename by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    var showDiscs by remember { mutableStateOf(false) }
    val discGroup = item.localDiscGroup
    val discChoice = item.localDiscChoice
    val scrapeStatusLine = when {
        scraping -> tr("local.scrape.running")
        game.scrapeStatus == ScrapeStatus.DONE -> tr("local.scrape.status.done", game.scrapeSource ?: "")
        game.scrapeStatus == ScrapeStatus.NOT_FOUND -> tr("local.scrape.status.not_found")
        game.scrapeStatus == ScrapeStatus.FAILED -> tr("local.scrape.status.failed")
        else -> tr("local.scrape.status.none")
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        sheetMaxWidth = 900.dp,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ── Cabecera: plataforma + favorito ──
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.platformLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 2.sp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                    modifier = Modifier.weight(1f),
                )
                FavoriteStar(favorite = stats.favorite, onClick = onToggleFavorite)
            }

            // ── Jugar ──
            Button(onClick = onPlay, enabled = item.launchable, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text(tr("local.play"), fontWeight = FontWeight.Bold)
            }

            // ── GENERAL ──
            GroupLabel(tr("local.group.general"))
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    LauncherOptionRow(
                        icon = Icons.Outlined.Edit,
                        title = tr("local.rename.title"),
                        value = game.title,
                        onClick = { showRename = true },
                    )
                    if (discGroup != null && discGroup.discCount > 1) {
                        LauncherOptionRow(
                            icon = Icons.Outlined.Album,
                            title = tr("local.discs.title"),
                            value = if (discChoice is LocalDiscChoice.Disc) tr("local.disc.number", discChoice.member.discNumber)
                            else tr("local.disc.playlist"),
                            onClick = { showDiscs = true },
                        )
                    }
                    GameStatsRows(stats)
                    LauncherOptionRow(
                        icon = Icons.Outlined.Folder,
                        title = tr("local.path.title"),
                        value = game.path,
                        onClick = {},
                    )
                }
            }

            // ── MEDIA ──
            GroupLabel(tr("launcher.group.media"))
            Panel {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    LauncherOptionRow(
                        icon = Icons.Outlined.Search,
                        title = tr("local.media.search"),
                        sub = scrapeStatusLine,
                        enabled = !scraping,
                        onClick = onRetryScrape,
                    )
                    LauncherOptionRow(
                        icon = Icons.Outlined.PhotoSizeSelectLarge,
                        title = tr("local.cover.choose"),
                        onClick = onPickCover,
                    )
                    LauncherOptionRow(
                        icon = Icons.Outlined.Image,
                        title = tr("local.media.search.cover"),
                        onClick = onPickMedia,
                    )
                    LauncherOptionRow(
                        icon = Icons.Outlined.Delete,
                        title = tr("local.remove"),
                        onClick = { confirmRemove = true },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showRename) {
        var draft by remember { mutableStateOf(game.title) }
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text(tr("local.rename.title")) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    label = { Text(tr("local.add.name")) },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = draft.trim() != game.title && draft.isNotBlank(),
                    onClick = { showRename = false; onRename(draft.trim()) },
                ) { Text(tr("local.save")) }
            },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text(tr("common.cancel")) } },
        )
    }
    if (showDiscs) {
        AlertDialog(
            onDismissRequest = { showDiscs = false },
            title = { Text(tr("local.discs.title")) },
            text = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                ) {
                    discGroup?.members?.forEach { member ->
                        FilterChip(
                            selected = (discChoice as? LocalDiscChoice.Disc)?.member?.id == member.id,
                            onClick = { showDiscs = false; onSelectDisc(member.id) },
                            label = { Text(tr("local.disc.number", member.discNumber)) },
                        )
                    }
                    discGroup?.playlistPath?.let {
                        FilterChip(
                            selected = discChoice is LocalDiscChoice.Playlist,
                            onClick = { showDiscs = false; onSelectDisc(LocalDiscGroup.PLAYLIST_CHOICE_ID) },
                            label = { Text(tr("local.disc.playlist")) },
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showDiscs = false }) { Text(tr("common.cancel")) } },
        )
    }
    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text(tr("local.remove")) },
            text = { Text(tr("local.remove.confirm", game.title)) },
            confirmButton = {
                TextButton(onClick = { confirmRemove = false; onRemove() }) {
                    Text(tr("common.delete"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text(tr("common.cancel")) } },
        )
    }
}
