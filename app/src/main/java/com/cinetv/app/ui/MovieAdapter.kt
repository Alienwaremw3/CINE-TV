package com.cinetv.app.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.cinetv.app.R
import com.cinetv.app.data.Movie

class MovieAdapter(
    private val movies: List<Movie>,
    private val onFocused: (Int) -> Unit,
    private val onSelected: (Movie) -> Unit
) : RecyclerView.Adapter<MovieAdapter.Holder>() {

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val poster: ImageView = view.findViewById(R.id.poster)
        val title: TextView = view.findViewById(R.id.title)
        val details: TextView = view.findViewById(R.id.details)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_movie, parent, false)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val movie = movies[position]
        holder.title.text = movie.title
        holder.details.text = "${movie.year} · ${movie.license}"
        holder.itemView.contentDescription = "${movie.title}, ${movie.year}, ${movie.credit}"
        holder.itemView.setOnClickListener { onSelected(movie) }
        holder.itemView.setOnFocusChangeListener { view, focused ->
            FocusEffect.animate(view, focused)
            val current = holder.bindingAdapterPosition
            if (focused && current != RecyclerView.NO_POSITION) onFocused(current)
        }
        ImageLoader.load(movie.posterUrl, holder.poster)
    }

    override fun getItemCount(): Int = movies.size
}
