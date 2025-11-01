package com.example.udbstudentapp.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.udbstudentapp.R
import com.example.udbstudentapp.databinding.FragmentHomeBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var auth: FirebaseAuth
    private lateinit var db: DatabaseReference

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        db = FirebaseDatabase.getInstance().reference

        setupGreeting()
        loadStats()
        loadNextClass()
        loadPendingTasks()
        loadLastNotes()
    }

    //aca saludo
    private fun setupGreeting() {
        val user = auth.currentUser
        val name = user?.displayName ?: "estudiante"

        val hour = java.util.Calendar.getInstance()
            .get(java.util.Calendar.HOUR_OF_DAY)

        val greet = when (hour) {
            in 5..11 -> getString(R.string.home_buenos_dias)
            in 12..17 -> getString(R.string.home_buenas_tardes)
            else -> getString(R.string.home_buenas_noches)
        }

        binding.tvGreeting.text = "$greet, $name"
        binding.tvSubGreeting.text = getString(R.string.home_sub_greeting)
    }


    private fun loadStats() {
        val uid = auth.currentUser?.uid ?: return

        // actividades
        db.child("actividades").child(uid)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    var pend = 0
                    for (c in snapshot.children) {
                        val completada =
                            c.child("completada").getValue(Boolean::class.java) ?: false
                        if (!completada) pend++
                    }
                    binding.tvActivitiesCount.text = pend.toString()
                }

                override fun onCancelled(error: DatabaseError) {}
            })

        // apuntes
        db.child("notes").child(uid)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    binding.tvNotesCount.text = snapshot.childrenCount.toString()
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    //  Próxima clase
    private fun loadNextClass() {
        val uid = auth.currentUser?.uid ?: return
        db.child("materias").child(uid)
            .limitToFirst(1)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (!snapshot.exists()) {
                        binding.tvNextClassTitle.text =
                            getString(R.string.home_next_class_empty)
                        binding.tvNextClassSubtitle.text =
                            getString(R.string.home_next_class_dash)
                        return
                    }

                    val first = snapshot.children.first()
                    val nombre =
                        first.child("nombre").getValue(String::class.java)
                            ?: "Materia sin nombre"
                    val hora =
                        first.child("horaInicio").getValue(String::class.java) ?: ""

                    binding.tvNextClassTitle.text = nombre
                    binding.tvNextClassSubtitle.text = hora
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    // Tareas pendientes
    private fun loadPendingTasks() {
        val uid = auth.currentUser?.uid ?: return
        db.child("actividades").child(uid)
            .orderByChild("completada").equalTo(false)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (!snapshot.exists()) {
                        binding.tvPendingTasks.text =
                            getString(R.string.home_pending_empty)
                        return
                    }

                    val first = snapshot.children.first()
                    val titulo = first.child("titulo").getValue(String::class.java)
                        ?: first.child("title").getValue(String::class.java)
                        ?: getString(R.string.home_task_untitled)

                    binding.tvPendingTasks.text = titulo
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }


    private fun loadLastNotes() {
        val uid = auth.currentUser?.uid ?: return
        db.child("notes").child(uid)
            .limitToLast(3)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (!snapshot.exists()) {
                        binding.tvLastNotes.text =
                            getString(R.string.home_notes_empty)
                        return
                    }

                    val lines = mutableListOf<String>()
                    for (c in snapshot.children) {
                        val title = (c.child("title").value
                            ?: c.child("titulo").value
                            ?: c.child("name").value
                            ?: getString(R.string.home_note_untitled)).toString()

                        val subject = (c.child("subject").value
                            ?: c.child("materia").value
                            ?: "").toString()

                        val line = if (subject.isNotBlank())
                            "$title • $subject"
                        else
                            title

                        lines.add(line)
                    }

                    binding.tvLastNotes.text = lines.lastOrNull()
                        ?: getString(R.string.home_notes_empty)
                }

                override fun onCancelled(error: DatabaseError) {}
            })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
