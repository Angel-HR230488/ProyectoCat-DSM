package com.example.udbstudentapp.ui.apuntes

import android.app.AlertDialog
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.udbstudentapp.R
import com.example.udbstudentapp.data.model.Note

class NoteAdapter(
    private val onOpen: (Note) -> Unit,
    private val onEdit: (Note) -> Unit,
    private val onDelete: (Note) -> Unit
) : RecyclerView.Adapter<NoteAdapter.VH>() {

    private val items: MutableList<Note> = mutableListOf()


    fun submit(list: List<Note>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_note, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val note = items[position]
        holder.bind(note, onOpen, onEdit, onDelete)
    }

    override fun getItemCount(): Int = items.size

    class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvSubject: TextView = itemView.findViewById(R.id.tvSubject)
        private val tvDescription: TextView = itemView.findViewById(R.id.tvDescription)


        private val tvActions: TextView = itemView.findViewById(R.id.tvActions)

        fun bind(
            note: Note,
            onOpen: (Note) -> Unit,
            onEdit: (Note) -> Unit,
            onDelete: (Note) -> Unit
        ) {
            tvTitle.text = note.title
            tvSubject.text = note.subject
            tvDescription.text = note.description

            // Abrir link tocando la tarjeta completa
            itemView.setOnClickListener { onOpen(note) }


            tvActions.setOnClickListener {
                val ctx = itemView.context
                val options = arrayOf("Ver", "Editar", "Eliminar")
                AlertDialog.Builder(ctx)
                    .setTitle(note.title.ifBlank { "Apunte" })
                    .setItems(options) { _, which ->
                        when (which) {
                            0 -> onOpen(note)
                            1 -> onEdit(note)
                            2 -> onDelete(note)
                        }
                    }
                    .show()
            }


            itemView.setOnLongClickListener {
                val ctx = itemView.context
                val options = arrayOf("Editar", "Eliminar")
                AlertDialog.Builder(ctx)
                    .setTitle(note.title.ifBlank { "Apunte" })
                    .setItems(options) { _, which ->
                        if (which == 0) onEdit(note) else onDelete(note)
                    }
                    .show()
                true
            }
        }
    }
}
