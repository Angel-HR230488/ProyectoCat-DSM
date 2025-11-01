package com.example.udbstudentapp.ui.horarios

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Spinner
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.udbstudentapp.R
import com.example.udbstudentapp.data.model.Materia
import com.example.udbstudentapp.databinding.DialogMateriaBinding
import com.example.udbstudentapp.databinding.FragmentHorariosBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class HorariosFragment : Fragment(R.layout.fragment_horarios) {

    private var _binding: FragmentHorariosBinding? = null
    private val binding get() = _binding!!

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseDatabase.getInstance().reference }
    private val materiasRef: DatabaseReference by lazy {
        val uid = auth.currentUser?.uid ?: "no-uid"
        db.child("materias").child(uid)
    }

    private val items = mutableListOf<ScheduleRow>()
    private lateinit var adapter: HorariosAdapter
    private var listener: ValueEventListener? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentHorariosBinding.bind(view)

        binding.tvSemana.text = "Tu horario"

        adapter = HorariosAdapter(items) { materia ->
            showAddOrEditDialog(existing = materia) // editar
        }
        binding.rvHorarios.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHorarios.adapter = adapter

        attachSwipeToDelete(binding.rvHorarios)

        listenMaterias()

        binding.fabAdd.setOnClickListener { showAddOrEditDialog(existing = null) }
    }

    //  Firebase
    private fun listenMaterias() {
        listener?.let { materiasRef.removeEventListener(it) }
        listener = materiasRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val materias = snapshot.children.mapNotNull { it.getValue(Materia::class.java) }
                    .sortedWith(compareBy({ diaOrden(it.dia) }, { it.horaInicio }))
                buildRows(materias)
            }
            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(requireContext(), "Error: ${error.message}", Toast.LENGTH_LONG).show()
            }
        })
    }

    private fun buildRows(materias: List<Materia>) {
        items.clear()
        var diaActual: String? = null
        materias.forEach { m ->
            if (m.dia != diaActual) {
                items += ScheduleRow.Day(m.dia)
                diaActual = m.dia
            }
            items += ScheduleRow.Clase(m)
        }
        adapter.notifyDataSetChanged()
    }

    private fun diaOrden(dia: String): Int = when (dia) {
        "Lunes" -> 1; "Martes" -> 2; "Miércoles" -> 3; "Jueves" -> 4
        "Viernes" -> 5; "Sábado" -> 6; "Domingo" -> 7
        else -> 8
    }

    //  Diálogo: agregar/editar
    private fun showAddOrEditDialog(existing: Materia?) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_materia, null, false)
        val b = DialogMateriaBinding.bind(dialogView)

        // Prefill si estamos editando
        existing?.let { m ->
            b.etNombre.setText(m.nombre)
            b.etProfesor.setText(m.profesor)
            b.etAula.setText(m.aula)
            b.etHoraInicio.setText(m.horaInicio)
            b.etHoraFin.setText(m.horaFin)
            // spinner día
            val dias = resources.getStringArray(R.array.dias_semana).toList()
            val idx = dias.indexOf(m.dia).takeIf { it >= 0 } ?: 0
            b.spDia.setSelection(idx)
            // chip color
            val chipId = when (m.colorHex) {
                "#E8F0FE" -> R.id.chipAzul
                "#E6F4EA" -> R.id.chipVerde
                "#FEF7E0" -> R.id.chipAmarillo
                "#F3E8FD" -> R.id.chipMorado
                else -> R.id.chipAzul
            }
            b.chipGroupColores.check(chipId)
        }

        // pickers de hora
        b.etHoraInicio.setOnClickListener { openTimePicker { h, m -> b.etHoraInicio.setText("%02d:%02d".format(h, m)) } }
        b.etHoraFin.setOnClickListener { openTimePicker { h, m -> b.etHoraFin.setText("%02d:%02d".format(h, m)) } }

        val title = if (existing == null) "Agregar clase" else "Editar clase"

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setView(dialogView)
            .setPositiveButton(if (existing == null) "Guardar" else "Actualizar", null)
            .setNegativeButton("Cancelar", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    val btn = dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE)
                    btn.setOnClickListener {
                        val nombre = b.etNombre.text?.toString()?.trim().orEmpty()
                        val profesor = b.etProfesor.text?.toString()?.trim().orEmpty()
                        val aula = b.etAula.text?.toString()?.trim().orEmpty()
                        val dia = (b.spDia as Spinner).selectedItem?.toString() ?: "Lunes"
                        val hIni = b.etHoraInicio.text?.toString()?.trim().orEmpty()
                        val hFin = b.etHoraFin.text?.toString()?.trim().orEmpty()
                        val color = when (b.chipGroupColores.checkedChipId) {
                            R.id.chipAzul -> "#E8F0FE"
                            R.id.chipVerde -> "#E6F4EA"
                            R.id.chipAmarillo -> "#FEF7E0"
                            R.id.chipMorado -> "#F3E8FD"
                            else -> "#E8F0FE"
                        }

                        var ok = true
                        if (nombre.isEmpty()) { b.tilNombre.error = "Requerido"; ok = false } else b.tilNombre.error = null
                        if (hIni.isEmpty()) { b.tilHoraInicio.error = "Requerido"; ok = false } else b.tilHoraInicio.error = null
                        if (hFin.isEmpty()) { b.tilHoraFin.error = "Requerido"; ok = false } else b.tilHoraFin.error = null
                        if (!ok) return@setOnClickListener

                        val id = existing?.id ?: (materiasRef.push().key ?: System.currentTimeMillis().toString())
                        val materia = Materia(id, nombre, profesor, aula, dia, hIni, hFin, color)

                        materiasRef.child(id).setValue(materia).addOnCompleteListener { t ->
                            if (t.isSuccessful) {
                                Toast.makeText(requireContext(),
                                    if (existing == null) "Clase agregada" else "Clase actualizada",
                                    Toast.LENGTH_SHORT).show()
                                dialog.dismiss()
                            } else {
                                Toast.makeText(requireContext(),
                                    t.exception?.localizedMessage ?: "Error al guardar",
                                    Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
            }.show()
    }

    // ------------------ Swipe para eliminar ------------------
    private fun attachSwipeToDelete(rv: RecyclerView) {
        val cb = object : ItemTouchHelper.SimpleCallback(0,
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {

            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ) = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val pos = viewHolder.adapterPosition
                if (pos == RecyclerView.NO_POSITION) {
                    return
                }
                val clase = adapter.getClaseAt(pos)
                if (clase == null) {
                    // era header; cancelar swipe
                    adapter.notifyItemChanged(pos)
                    return
                }

                // Confirmación
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Eliminar clase")
                    .setMessage("¿Quieres eliminar ${clase.nombre}?")
                    .setNegativeButton("Cancelar") { d, _ ->
                        adapter.notifyItemChanged(pos)
                        d.dismiss()
                    }
                    .setPositiveButton("Eliminar") { d, _ ->
                        val ref = materiasRef.child(clase.id)
                        ref.removeValue().addOnCompleteListener { t ->
                            if (!t.isSuccessful) {
                                Toast.makeText(requireContext(),
                                    t.exception?.localizedMessage ?: "No se pudo eliminar",
                                    Toast.LENGTH_LONG).show()
                                adapter.notifyItemChanged(pos)
                            } else {
                                // Snackbar con deshacer (reinsertar)
                                Snackbar.make(binding.root, "Clase eliminada", Snackbar.LENGTH_LONG)
                                    .setAction("DESHACER") {
                                        ref.setValue(clase) // volvemos a guardarla
                                    }.show()
                            }
                        }
                        d.dismiss()
                    }
                    .setOnDismissListener {
                        // por si se cerró sin eliminar, restauramos visualmente
                        adapter.notifyItemChanged(pos)
                    }
                    .show()
            }
        }
        ItemTouchHelper(cb).attachToRecyclerView(rv)
    }

    private fun openTimePicker(onPicked: (Int, Int) -> Unit) {
        val now = java.util.Calendar.getInstance()
        TimePickerDialog(
            requireContext(),
            { _, h, m -> onPicked(h, m) },
            now.get(java.util.Calendar.HOUR_OF_DAY),
            now.get(java.util.Calendar.MINUTE),
            true
        ).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        listener?.let { materiasRef.removeEventListener(it) }
        _binding = null
    }
}
