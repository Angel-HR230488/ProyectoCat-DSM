package com.example.udbstudentapp.ui.apuntes

import android.os.Bundle
import android.text.TextUtils
import android.util.Patterns
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import com.example.udbstudentapp.R
import com.example.udbstudentapp.data.model.Note
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class AddEditNoteDialog : DialogFragment() {

    companion object {
        private const val ARG_NOTE = "arg_note"
        fun newInstance(note: Note?): AddEditNoteDialog {
            val d = AddEditNoteDialog()
            val b = Bundle()
            b.putSerializable(ARG_NOTE, note)
            d.arguments = b
            return d
        }
    }

    private var note: Note? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        note = arguments?.getSerializable(ARG_NOTE) as? Note
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): AlertDialog {
        val v = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_note, null, false)

        val etTitle: EditText = v.findViewById(R.id.etTitle)
        val etSubject: EditText = v.findViewById(R.id.etSubject)
        val etDescription: EditText = v.findViewById(R.id.etDescription)
        val etUrl: EditText = v.findViewById(R.id.etUrl)

        // Prefill si es editar
        note?.let {
            etTitle.setText(it.title)
            etSubject.setText(it.subject)
            etDescription.setText(it.description)
            etUrl.setText(it.url)
        }

        return AlertDialog.Builder(requireContext())
            .setTitle(if (note == null) "Agregar apunte" else "Editar apunte")
            .setView(v)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Guardar") { _, _ ->
                val title = etTitle.text.toString().trim()
                val subject = etSubject.text.toString().trim()
                val description = etDescription.text.toString().trim()
                val url = etUrl.text.toString().trim()

                if (title.isEmpty()) {
                    Toast.makeText(requireContext(), "El título es obligatorio", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (url.isNotEmpty() && !Patterns.WEB_URL.matcher(url).matches()) {
                    Toast.makeText(requireContext(), "URL inválida", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val uid = FirebaseAuth.getInstance().currentUser?.uid
                if (uid == null) {
                    Toast.makeText(requireContext(), "Inicia sesión para guardar", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val ref = FirebaseDatabase.getInstance().reference.child("notes").child(uid)
                val now = System.currentTimeMillis()

                if (note == null) {
                    val key = ref.push().key ?: return@setPositiveButton
                    val newNote = Note(
                        id = key,
                        title = title,
                        subject = subject,
                        description = description,
                        url = url,
                        date = now
                    )
                    ref.child(key).setValue(newNote)
                        .addOnFailureListener {
                            Toast.makeText(requireContext(), it.message, Toast.LENGTH_SHORT).show()
                        }
                } else {
                    val n = note!!.copy(
                        title = title,
                        subject = subject,
                        description = description,
                        url = url
                    )
                    ref.child(n.id).setValue(n)
                        .addOnFailureListener {
                            Toast.makeText(requireContext(), it.message, Toast.LENGTH_SHORT).show()
                        }
                }
            }
            .create()
    }
}
