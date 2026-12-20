package com.cinetv.app.data

import android.content.Context

/** Guarda solo la última película vista y la posición de cada una. */
class Prefs(context: Context) {
    private val store = context.getSharedPreferences("cinetv", Context.MODE_PRIVATE)

    var lastMovieId: String?
        get() = store.getString("last_movie", null)
        set(value) = store.edit().putString("last_movie", value).apply()

    fun position(id: String): Long = store.getLong("position_$id", 0L)

    fun savePosition(id: String, positionMs: Long) {
        store.edit().putLong("position_$id", positionMs).apply()
    }
}
