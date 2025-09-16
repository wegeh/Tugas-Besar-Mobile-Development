package com.example.purritify.ui.screens.library

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.purritify.R
import com.example.purritify.ui.models.SongData
import android.util.Log

class SongsAdapter(
    private val onSongClick: (SongData) -> Unit,
    private val onMoreClick: (SongData) -> Unit
) : ListAdapter<SongData, SongsAdapter.SongViewHolder>(SongDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SongViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_song, parent, false)
        return SongViewHolder(view)
    }

    override fun onBindViewHolder(holder: SongViewHolder, position: Int) {
        val song = getItem(position)
        Log.d("SongsAdapter", "Binding song: ${song.title}, URL: ${song.imageUrl}")
        holder.bind(song)
    }

    inner class SongViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val imageViewAlbum: ImageView = itemView.findViewById(R.id.imageViewAlbum)
        private val textViewTitle: TextView = itemView.findViewById(R.id.textViewTitle)
        private val textViewArtist: TextView = itemView.findViewById(R.id.textViewArtist)
        private val buttonMore: ImageView = itemView.findViewById(R.id.buttonMore)

        init {
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onSongClick(getItem(position))
                }
            }

            buttonMore.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onMoreClick(getItem(position)) // <- Trigger callback
                }
            }
        }

        fun bind(song: SongData) {
            textViewTitle.text = song.title
            textViewArtist.text = song.artist

            try {
                imageViewAlbum.load(song.imageUrl) {
                    crossfade(true)
                    placeholder(R.drawable.placeholder_album)
                    error(R.drawable.placeholder_album)
                }
            } catch (e: Exception) {
                Log.e("SongsAdapter", "Image loading failed for URL: ${song.imageUrl}", e)
            }
        }
    }

    class SongDiffCallback : DiffUtil.ItemCallback<SongData>() {
        override fun areItemsTheSame(oldItem: SongData, newItem: SongData): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: SongData, newItem: SongData): Boolean {
            return oldItem == newItem
        }
    }
}