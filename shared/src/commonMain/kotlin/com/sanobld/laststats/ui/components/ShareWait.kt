package com.sanobld.laststats.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import com.sanobld.laststats.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Counts the pictures still loading inside a share card. The picture is taken once they are
 * all there (before, a fixed wait sometimes shared a card with grey placeholders).
 */
class ShareWait {
    var pending by mutableIntStateOf(0)
        private set

    fun begin() {
        pending++
    }

    fun end() {
        if (pending > 0) pending--
    }

    /** Waits for the card to settle: every picture loaded (at most [maxMs]), then one more frame. */
    suspend fun awaitReady(maxMs: Long = 7000) {
        delay(350)
        withTimeoutOrNull(maxMs) {
            // A picture often starts loading right after its address is found: wait until
            // nothing has been loading for a short moment
            while (true) {
                snapshotFlow { pending }.first { it == 0 }
                delay(300)
                if (pending == 0) break
            }
        }
        delay(150)
    }
}

/** The share card being drawn, or null outside a share. */
val LocalShareWait = staticCompositionLocalOf<ShareWait?> { null }

/** Content of a share card: no animations (the picture shows the final state) and pictures tracked. */
@Composable
fun ShareContent(wait: ShareWait, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalShareWait provides wait, LocalReducedMotion provides true) { content() }
}
