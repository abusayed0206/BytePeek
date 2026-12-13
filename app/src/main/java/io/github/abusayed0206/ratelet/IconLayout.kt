package io.github.abusayed0206.ratelet

internal data class IconLayout(val centerX: Float, val scale: Float, val height: Float) {
    companion object {
        fun fit(width: Int, height: Int, suffix: Boolean): IconLayout {
            require(width > 0 && height > 0)
            val usable = if (suffix) 27f else 37f
            val scale = minOf(29f / height, usable / width)
            return IconLayout(if (suffix) 14.5f else 19.5f, scale, height * scale)
        }
    }
}
