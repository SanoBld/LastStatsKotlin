package com.sanobld.laststats.ui.screens.recap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanobld.laststats.AppContainer
import com.sanobld.laststats.core.L
import com.sanobld.laststats.core.tx
import com.sanobld.laststats.data.local.Prefs
import com.sanobld.laststats.data.local.collectAsState
import com.sanobld.laststats.ui.components.M3Chip
import com.sanobld.laststats.ui.theme.FontCatalog
import com.sanobld.laststats.ui.theme.ImageShapeCount
import com.sanobld.laststats.ui.theme.resolveImageShape

/**
 * Remembers the look of the app before the person changes it for the share image,
 * so [restore] can put it back when the recap is closed.
 */
internal class YrStyleBackup {
    private var saved = false

    /** True while the look differs from the saved one, so the sheet can offer "Reset". */
    var dirty by androidx.compose.runtime.mutableStateOf(false)
        private set
    private var accent = ""
    private var dynamic = false
    private var nowPlaying = false
    private var artwork = false
    private var dayNight = false
    private var theme = ""
    private var font = ""
    private var harmony = ""
    private var shape = ""
    private var coverColours = true

    /** Saves the current look the first time it is called. */
    fun save() {
        if (saved) return
        val s = AppContainer.instance.settings
        accent = s.get(Prefs.accent)
        dynamic = s.get(Prefs.useDynamicColor)
        nowPlaying = s.get(Prefs.useNowPlayingColor)
        artwork = s.get(Prefs.artworkColorTheme)
        dayNight = s.get(Prefs.useDayNightAccent)
        theme = s.get(Prefs.theme)
        font = s.get(Prefs.appFont)
        harmony = s.get(Prefs.colorHarmony)
        shape = s.get(Prefs.imageShape)
        coverColours = s.get(Prefs.yearCoverColours)
        saved = true
        dirty = true
        // Kept on disk: if the app is closed before [restore], the next recap puts the look back
        s.put(
            Prefs.yearStyleBackup,
            listOf(
                accent, flag(dynamic), flag(nowPlaying), flag(artwork), flag(dayNight),
                theme, font, harmony, shape, flag(coverColours),
            ).joinToString(SEP),
        )
    }

    /** Puts back a look left behind by a recap that was closed without [restore] (the app was killed). */
    fun recoverLeftover() {
        val s = AppContainer.instance.settings
        val raw = s.get(Prefs.yearStyleBackup)
        if (raw.isEmpty()) return
        val p = raw.split(SEP)
        if (p.size == 10) {
            accent = p[0]; dynamic = p[1] == "1"; nowPlaying = p[2] == "1"; artwork = p[3] == "1"
            dayNight = p[4] == "1"; theme = p[5]; font = p[6]; harmony = p[7]; shape = p[8]
            coverColours = p[9] == "1"
            saved = true
            restore()
        } else {
            s.put(Prefs.yearStyleBackup, "")
        }
    }

    private fun flag(b: Boolean) = if (b) "1" else "0"

    fun restore() {
        if (!saved) return
        saved = false
        dirty = false
        val s = AppContainer.instance.settings
        s.put(Prefs.yearStyleBackup, "")
        s.put(Prefs.accent, accent)
        s.put(Prefs.useDynamicColor, dynamic)
        s.put(Prefs.useNowPlayingColor, nowPlaying)
        s.put(Prefs.artworkColorTheme, artwork)
        s.put(Prefs.useDayNightAccent, dayNight)
        s.put(Prefs.theme, theme)
        s.put(Prefs.appFont, font)
        s.put(Prefs.colorHarmony, harmony)
        s.put(Prefs.imageShape, shape)
        s.put(Prefs.yearCoverColours, coverColours)
    }
}

private const val SEP = "\u001F"

private val Swatches = listOf(
    "#7C3AED", "#6366F1", "#1D4ED8", "#0EA5E9", "#14B8A6", "#16A34A", "#EAB308", "#F97316", "#E11D48", "#EC4899",
)
private val Harmonies = listOf("mono", "tinted", "classic", "vivid", "soft")

/** Colour, harmony, theme, shape and font, for the look of the share image. Changes are undone when the recap closes. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun YearRecapStyleSheet(backup: YrStyleBackup, onDismiss: () -> Unit) {
    val sc = MaterialTheme.colorScheme
    val settings = AppContainer.instance.settings
    val accent by settings.collectAsState(Prefs.accent)
    val harmony by settings.collectAsState(Prefs.colorHarmony)
    val theme by settings.collectAsState(Prefs.theme)
    val shape by settings.collectAsState(Prefs.imageShape)
    val font by settings.collectAsState(Prefs.appFont)

    val coverColours by settings.collectAsState(Prefs.yearCoverColours)

    // Half open and without a dark veil: the card stays visible above the sheet and shows each change live
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
        scrimColor = Color.Transparent,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(tx("yr_style"), Modifier.weight(1f), color = sc.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Black)
                // Puts the look of the app back as it was before the first change
                if (backup.dirty) M3Chip(tx("yr_style_reset"), false, { backup.restore() }, icon = Icons.Rounded.Restore, compact = true)
            }
            SheetTitle(tx("yr_accent_t"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // The story follows the colours of each cover by default. Choosing a colour below turns that off, so it needs a way back.
                M3Chip(
                    tx("yr_cover_colours"), coverColours,
                    { backup.save(); settings.put(Prefs.yearCoverColours, true) },
                    icon = Icons.Rounded.AutoAwesome,
                )
                for (hex in Swatches) {
                    val c = Color(0xFF000000L.toInt() or hex.substring(1).toLong(16).toInt())
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(c)
                            .border(
                                BorderStroke(3.dp, if (!coverColours && accent.equals(hex, true)) sc.onSurface else Color.Transparent),
                                CircleShape,
                            )
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                backup.save()
                                settings.put(Prefs.useDynamicColor, false)
                                settings.put(Prefs.useNowPlayingColor, false)
                                settings.put(Prefs.artworkColorTheme, false)
                                settings.put(Prefs.useDayNightAccent, false)
                                // The story follows the cover colours by default: a chosen colour turns that off
                                settings.put(Prefs.yearCoverColours, false)
                                settings.put(Prefs.accent, hex)
                            },
                    )
                }
            }
            SheetTitle(tx("ap_harmony_title"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (k in Harmonies) {
                    M3Chip(tx("ap_harmony_$k"), harmony == k, { backup.save(); settings.put(Prefs.colorHarmony, k) })
                }
            }
            SheetTitle(L.settingsTheme)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                M3Chip(L.settingsThemeLight, theme == "light", { backup.save(); settings.put(Prefs.theme, "light") }, icon = Icons.Rounded.LightMode)
                M3Chip(L.settingsThemeDark, theme != "light", { backup.save(); settings.put(Prefs.theme, "dark") }, icon = Icons.Rounded.DarkMode)
            }
            SheetTitle(tx("shape_title"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val modes = listOf("mix") + (0 until ImageShapeCount).map { "shape:$it" }
                for (m in modes) {
                    val on = shape == m
                    val bg = if (on) sc.primary else sc.secondaryContainer
                    val s = if (m == "mix") CircleShape else resolveImageShape(m, 0)
                    Box(
                        Modifier.size(44.dp).clip(s).background(bg)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                                backup.save()
                                settings.put(Prefs.imageShape, m)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (m == "mix") Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(20.dp), tint = if (on) sc.onPrimary else sc.onSecondaryContainer)
                    }
                }
            }
            SheetTitle(tx("txt_font"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (o in FontCatalog.options) {
                    M3Chip(
                        if (o.key.isEmpty()) tx("txt_font_def") else o.label,
                        font == o.key,
                        { backup.save(); settings.put(Prefs.appFont, o.key) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetTitle(t: String) {
    Text(
        t, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.padding(top = 18.dp, bottom = 10.dp),
    )
}
