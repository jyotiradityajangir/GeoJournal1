package com.example.geojournal

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.firebase.ui.firestore.FirestoreRecyclerAdapter
import com.firebase.ui.firestore.FirestoreRecyclerOptions
import java.text.SimpleDateFormat
import java.util.Locale

class JournalAdapter(options: FirestoreRecyclerOptions<JournalEntry>) :
    FirestoreRecyclerAdapter<JournalEntry, JournalAdapter.JournalViewHolder>(options) {

    class JournalViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageView: ImageView = itemView.findViewById(R.id.imageViewEntry)
        val notesView: TextView = itemView.findViewById(R.id.textViewNotes)
        val dateView: TextView = itemView.findViewById(R.id.textViewDate)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): JournalViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.entry_item, parent, false)
        return JournalViewHolder(view)
    }

    override fun onBindViewHolder(holder: JournalViewHolder, position: Int, model: JournalEntry) {
        // Set the text
        holder.notesView.text = model.notes

        // Load the image using Coil
        holder.imageView.load(model.imageUrl) {
            crossfade(true)
            placeholder(android.R.drawable.ic_menu_gallery)
        }

        // Format the date
        if (model.timestamp != null) {
            val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            holder.dateView.text = sdf.format(model.timestamp.toDate())
        }
    }
}