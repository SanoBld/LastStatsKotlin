package com.sanobld.laststats.ui.navigation

/** Opens the detail screen of an item. [type] is "artists", "albums" or "tracks". The detail screen sets [opener]. */
object DetailLauncher {
    var opener: ((type: String, name: String, artist: String) -> Unit)? = null

    fun open(type: String, name: String, artist: String) {
        opener?.invoke(type, name, artist)
    }
}
