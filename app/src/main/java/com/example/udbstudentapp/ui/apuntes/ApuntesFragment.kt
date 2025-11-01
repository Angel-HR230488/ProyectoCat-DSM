package com.example.udbstudentapp.ui.apuntes

import android.app.AlertDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.udbstudentapp.R
import com.example.udbstudentapp.data.model.Note
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class ApuntesFragment : Fragment() {

    // Firebase
    private lateinit var auth: FirebaseAuth
    private lateinit var db: DatabaseReference

    // UI
    private lateinit var rvNotes: RecyclerView
    private lateinit var fabAdd: FloatingActionButton
    private lateinit var etQuery: TextInputEditText
    private lateinit var tvEmpty: View

    // Listado + adapter
    private val allNotes: MutableList<Note> = mutableListOf()
    private lateinit var adapter: NoteAdapter
    private lateinit var layoutManager: LinearLayoutManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        auth = FirebaseAuth.getInstance()
        db = FirebaseDatabase.getInstance().reference
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_apuntes, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        rvNotes = view.findViewById(R.id.rvNotes)
        fabAdd = view.findViewById(R.id.fabAddNote)
        etQuery = view.findViewById(R.id.etQuery)
        tvEmpty = view.findViewById(R.id.tvEmpty)

        layoutManager = LinearLayoutManager(requireContext())
        rvNotes.layoutManager = layoutManager

        adapter = NoteAdapter(
            onOpen = { note -> openLink(note.url) },
            onEdit = { note -> showAddOrEditDialog(note) },
            onDelete = { note -> confirmDelete(note) }
        )
        rvNotes.adapter = adapter


        fabAdd.setOnClickListener { showAddOrEditDialog(null) }

        etQuery.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = Unit
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filter(s?.toString().orEmpty())
            }
        })

        listenNotes()
    }

    private fun userNotesRef(): DatabaseReference {
        val uid = auth.currentUser?.uid ?: return db.child("notes").child("no_user")
        return db.child("notes").child(uid)
    }

    private fun listenNotes() {
        userNotesRef().addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                allNotes.clear()
                for (child in snapshot.children) {
                    val note = child.getValue(Note::class.java)
                    if (note != null) allNotes.add(note)
                }
                allNotes.sortBy { it.title.lowercase() }
                adapter.submit(allNotes)
                tvEmpty.visibility = if (allNotes.isEmpty()) View.VISIBLE else View.GONE
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(requireContext(), "Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun filter(query: String) {
        if (query.isBlank()) {
            adapter.submit(allNotes)
            return
        }
        val q = query.trim().lowercase()
        val filtered = allNotes.filter {
            it.title.lowercase().contains(q) ||
                    it.subject.lowercase().contains(q) ||
                    it.description.lowercase().contains(q)
        }
        adapter.submit(filtered)
    }

    private fun showAddOrEditDialog(toEdit: Note?) {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_add_note, null, false)

        val etTitle: EditText = dialogView.findViewById(R.id.etTitle)
        val etSubject: EditText = dialogView.findViewById(R.id.etSubject)
        val etDescription: EditText = dialogView.findViewById(R.id.etDescription)
        val etUrl: EditText = dialogView.findViewById(R.id.etUrl)

        if (toEdit != null) {
            etTitle.setText(toEdit.title)
            etSubject.setText(toEdit.subject)
            etDescription.setText(toEdit.description)
            etUrl.setText(toEdit.url)
        }

        AlertDialog.Builder(requireContext())
            .setTitle(if (toEdit == null) "Nuevo apunte" else "Editar apunte")
            .setView(dialogView)
            .setPositiveButton(if (toEdit == null) "Guardar" else "Actualizar") { d, _ ->
                val title = etTitle.text.toString().trim()
                val subject = etSubject.text.toString().trim()
                val description = etDescription.text.toString().trim()
                val url = etUrl.text.toString().trim()

                if (title.isEmpty() || subject.isEmpty()) {
                    Toast.makeText(requireContext(), "Título y materia son obligatorios", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val notesRef = userNotesRef()
                val id = toEdit?.id ?: notesRef.push().key.orEmpty()

                val note = Note(
                    id = id,
                    title = title,
                    subject = subject,
                    description = description,
                    url = url
                )

                notesRef.child(id).setValue(note)
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "Guardado", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(requireContext(), "Error al guardar", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun confirmDelete(note: Note) {
        AlertDialog.Builder(requireContext())
            .setTitle("Eliminar")
            .setMessage("¿Eliminar \"${note.title}\"?")
            .setPositiveButton("Sí") { _, _ ->
                userNotesRef().child(note.id).removeValue()
                    .addOnSuccessListener {
                        Toast.makeText(requireContext(), "Eliminado", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener {
                        Toast.makeText(requireContext(), "Error al eliminar", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("No", null)
            .show()
    }

    private fun openLink(url: String) {
        if (url.isBlank()) {
            Toast.makeText(requireContext(), "Este apunte no tiene link", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(requireContext(), "Link inválido", Toast.LENGTH_SHORT).show()
        }
    }
}
