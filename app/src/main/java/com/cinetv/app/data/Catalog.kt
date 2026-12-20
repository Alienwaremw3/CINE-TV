package com.cinetv.app.data

import android.content.Context
import org.json.JSONArray

data class Movie(
    val id: String,
    val title: String,
    val year: Int,
    val license: String,
    val credit: String
) {
    val posterUrl: String get() = "https://archive.org/services/img/$id"
}

/** Selección fija incluida en la app (assets/catalog.json). */
object Catalog {
    fun load(context: Context): List<Movie> {
        val text = context.assets.open("catalog.json").bufferedReader().use { it.readText() }
        val array = JSONArray(text)
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            Movie(
                id = item.getString("id"),
                title = item.getString("title"),
                year = item.getInt("year"),
                license = item.getString("license"),
                credit = item.getString("credit")
            )
        }
    }
}
