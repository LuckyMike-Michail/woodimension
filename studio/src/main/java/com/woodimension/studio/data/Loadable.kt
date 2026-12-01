package com.woodimension.studio.data

/** What a screen knows about data it's fetching. Never a made-up value. */
sealed interface Loadable<out T> {
    data object Loading : Loadable<Nothing>
    data class Loaded<T>(val value: T) : Loadable<T>
    data class Failed(val message: String) : Loadable<Nothing>
}
