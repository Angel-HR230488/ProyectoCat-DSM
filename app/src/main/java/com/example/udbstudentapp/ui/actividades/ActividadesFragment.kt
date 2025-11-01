package com.example.udbstudentapp.ui.actividades

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.udbstudentapp.R
import com.example.udbstudentapp.data.model.Actividad
import com.example.udbstudentapp.data.model.Materia
import com.example.udbstudentapp.databinding.DialogActividadBinding
import com.example.udbstudentapp.databinding.DialogMateriaSimpleBinding
import com.example.udbstudentapp.databinding.FragmentActividadesBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.util.Calendar

class ActividadesFragment : Fragment(R.layout.fragment_actividades) {

    private var _binding: FragmentActividadesBinding? = null
    private val binding get() = _binding!!

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseDatabase.getInstance().reference }
    private val materiasRef by lazy { db.child("materias").child(auth.currentUser?.uid ?: "no-uid") }
    private val actividadesRef by lazy { db.child("actividades").child(auth.currentUser?.uid ?: "no-uid") }

    private val rows = mutableListOf<ActRow>()
    private lateinit var adapter: ActividadesAdapter

    private var materias: List<Materia> = emptyList()
    private var lisMateriasListener: ValueEventListener? = null
    private var lisActividadesListener: ValueEventListener? = null
    private var actividadesMap: Map<String, List<Actividad>> = emptyMap()

    // Estado expandido/colapsado por materiaId
    private val expandedMaterias = mutableSetOf<String>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentActividadesBinding.bind(view)

        adapter = ActividadesAdapter(
            items = rows,
            onEditActividad = { showActividadDialog(existing = it) },
            onToggleCompletada = { a, checked -> toggleCompletada(a, checked) },
            onHeaderClick = { materiaId -> toggleMateria(materiaId) }
        )

        binding.rvActividades.layoutManager = LinearLayoutManager(requireContext())
        binding.rvActividades.adapter = adapter
        attachSwipeToDelete(binding.rvActividades)

        binding.fabAddMateria.setOnClickListener { showAddMateriaDialog() }
        binding.fabAddActividad.setOnClickListener { showActividadDialog(existing = null) }

        listenMaterias()
        listenActividades()
    }

    //  Firebase listeners
    private fun listenMaterias() {
        lisMateriasListener?.let { materiasRef.removeEventListener(it) }
        lisMateriasListener = materiasRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                materias = snapshot.children.mapNotNull { it.getValue(Materia::class.java) }
                rebuildRows()
            }
            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(requireContext(), error.message, Toast.LENGTH_LONG).show()
            }
        })
    }

    private fun listenActividades() {
        lisActividadesListener?.let { actividadesRef.removeEventListener(it) }
        lisActividadesListener = actividadesRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val nuevoMapa = mutableMapOf<String, List<Actividad>>()
                for (materiaSnap in snapshot.children) {
                    val materiaId = materiaSnap.key ?: continue
                    val acts = mutableListOf<Actividad>()
                    for (actSnap in materiaSnap.children) {
                        val act = runCatching { actSnap.getValue(Actividad::class.java) }.getOrNull()
                        if (act != null && act.id.isNotBlank()) acts += act
                    }
                    nuevoMapa[materiaId] = acts.sortedBy { (it.fecha) + " " + (it.hora) }
                }
                actividadesMap = nuevoMapa
                rebuildRows()
            }
            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(requireContext(), error.message, Toast.LENGTH_LONG).show()
            }
        })
    }


    private fun rebuildRows() {
        rows.clear()
        materias.forEach { m ->
            val acts = actividadesMap[m.id].orEmpty()
            val promedio = calcPromedio(acts)
            val ponderado = acts.sumOf { it.porcentaje }.coerceAtMost(100.0)

            val expanded = expandedMaterias.contains(m.id)

            rows += ActRow.MateriaHeader(
                materia = m,
                promedio = promedio,
                resumen = "${acts.size} actividades • ${ponderado.toInt()}% ponderado",
                expanded = expanded
            )

            if (expanded) {
                acts.forEach { a -> rows += ActRow.ActividadRow(a) }
            }
        }
        adapter.notifyDataSetChanged()
    }

    private fun toggleMateria(materiaId: String) {
        if (expandedMaterias.contains(materiaId)) expandedMaterias.remove(materiaId)
        else expandedMaterias.add(materiaId)
        rebuildRows()
    }

    private fun calcPromedio(acts: List<Actividad>): Double {
        val total = acts.filter { it.calificada && it.nota != null }
            .sumOf { (it.nota ?: 0.0) * ((it.porcentaje).coerceIn(0.0, 100.0) / 100.0) }
        return String.format("%.1f", total).toDouble()
    }

    // -------------------- diálogos --------------------
    private fun showAddMateriaDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_materia_simple, null, false)
        val b = DialogMateriaSimpleBinding.bind(dialogView)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Agregar materia")
            .setView(dialogView)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Guardar") { _, _ ->
                val nombre = b.etNombre.text?.toString()?.trim().orEmpty()
                if (nombre.isEmpty()) {
                    Toast.makeText(requireContext(), "Nombre requerido", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val id = materiasRef.push().key ?: System.currentTimeMillis().toString()
                val m = Materia(
                    id = id, nombre = nombre,
                    profesor = "", aula = "", dia = "",
                    horaInicio = "", horaFin = "", colorHex = "#E8F0FE"
                )
                materiasRef.child(id).setValue(m)
            }
            .show()
    }

    private fun showActividadDialog(existing: Actividad?) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_actividad, null, false)
        val b = DialogActividadBinding.bind(dialogView)

        val nombres = materias.map { it.nombre }
        b.spMateria.adapter = ArrayAdapter(requireContext(),
            android.R.layout.simple_spinner_dropdown_item, nombres)

        existing?.let { a ->
            b.etTitulo.setText(a.titulo)
            b.etFecha.setText(a.fecha)
            b.etHora.setText(a.hora)
            b.etPorcentaje.setText(a.porcentaje.toString())
            b.chkCompletada.isChecked = a.completada
            b.chkCalificada.isChecked = a.calificada
            if (a.calificada) {
                b.tilNota.visibility = View.VISIBLE
                b.etNota.setText(a.nota?.toString() ?: "")
            }
            val idx = materias.indexOfFirst { it.id == a.materiaId }.takeIf { it >= 0 } ?: 0
            b.spMateria.setSelection(idx)
        }

        b.etFecha.setOnClickListener { openDatePicker { y, m, d -> b.etFecha.setText("%04d-%02d-%02d".format(y, m+1, d)) } }
        b.etHora.setOnClickListener { openTimePicker { h, mi -> b.etHora.setText("%02d:%02d".format(h, mi)) } }
        b.chkCalificada.setOnCheckedChangeListener { _, checked ->
            b.tilNota.visibility = if (checked) View.VISIBLE else View.GONE
        }

        val title = if (existing == null) "Agregar actividad" else "Editar actividad"
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setView(dialogView)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton(if (existing == null) "Guardar" else "Actualizar", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    val btn = dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE)
                    btn.setOnClickListener {
                        if (materias.isEmpty()) {
                            Toast.makeText(requireContext(), "Primero crea una materia", Toast.LENGTH_LONG).show()
                            return@setOnClickListener
                        }
                        val titulo = b.etTitulo.text?.toString()?.trim().orEmpty()
                        val fecha = b.etFecha.text?.toString()?.trim().orEmpty()
                        val hora  = b.etHora.text?.toString()?.trim().orEmpty()

                        val porcentajeTxt = b.etPorcentaje.text?.toString()
                            ?.replace(',', '.')?.trim().orEmpty()
                        val porcentaje = porcentajeTxt.toDoubleOrNull()
                        if (titulo.isEmpty()) { b.tilTitulo.error = "Requerido"; return@setOnClickListener } else b.tilTitulo.error = null
                        if (porcentaje == null || porcentaje < 0.0 || porcentaje > 100.0) {
                            b.tilPorcentaje.error = "0..100"; return@setOnClickListener
                        } else b.tilPorcentaje.error = null

                        val completada = b.chkCompletada.isChecked
                        val calificada = b.chkCalificada.isChecked

                        val notaTxt = b.etNota.text?.toString()?.replace(',', '.')?.trim().orEmpty()
                        val nota = if (calificada) notaTxt.toDoubleOrNull() else null
                        if (calificada && (nota == null || nota < 0.0 || nota > 10.0)) {
                            b.tilNota.error = "0..10"; return@setOnClickListener
                        } else b.tilNota.error = null

                        val materiaSel = materias[(b.spMateria as Spinner).selectedItemPosition]
                        val id = existing?.id
                            ?: (actividadesRef.child(materiaSel.id).push().key ?: System.currentTimeMillis().toString())

                        val actividad = Actividad(
                            id = id,
                            materiaId = materiaSel.id,
                            titulo = titulo,
                            fecha = fecha,
                            hora = hora,
                            porcentaje = porcentaje,
                            completada = completada,
                            calificada = calificada,
                            nota = if (calificada) nota else null
                        )

                        actividadesRef.child(materiaSel.id).child(id).setValue(actividad).addOnCompleteListener {
                            if (it.isSuccessful) dialog.dismiss()
                            else Toast.makeText(requireContext(), it.exception?.localizedMessage ?: "Error", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }.show()
    }

    // acciones
    private fun toggleCompletada(a: Actividad, checked: Boolean) {
        actividadesRef.child(a.materiaId).child(a.id).child("completada").setValue(checked)
    }

    private fun attachSwipeToDelete(rv: RecyclerView) {
        val cb = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, t: RecyclerView.ViewHolder) = false
            override fun onSwiped(vh: RecyclerView.ViewHolder, dir: Int) {
                val pos = vh.adapterPosition
                val act = adapter.getActividadAt(pos)
                if (act == null) { adapter.notifyItemChanged(pos); return }
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Eliminar actividad")
                    .setMessage("¿Eliminar \"${act.titulo}\"?")
                    .setNegativeButton("Cancelar") { d,_ -> adapter.notifyItemChanged(pos); d.dismiss() }
                    .setPositiveButton("Eliminar") { d,_ ->
                        val ref = actividadesRef.child(act.materiaId).child(act.id)
                        ref.removeValue().addOnCompleteListener { t ->
                            if (!t.isSuccessful) {
                                Toast.makeText(requireContext(), t.exception?.localizedMessage ?: "Error", Toast.LENGTH_LONG).show()
                                adapter.notifyItemChanged(pos)
                            } else {
                                Snackbar.make(binding.root, "Actividad eliminada", Snackbar.LENGTH_LONG)
                                    .setAction("DESHACER") { ref.setValue(act) }
                                    .show()
                            }
                        }
                        d.dismiss()
                    }
                    .setOnDismissListener { adapter.notifyItemChanged(pos) }
                    .show()
            }
        }
        ItemTouchHelper(cb).attachToRecyclerView(rv)
    }

    //  pickers
    private fun openDatePicker(onPicked: (Int, Int, Int) -> Unit) {
        val cal = Calendar.getInstance()
        DatePickerDialog(requireContext(),
            { _, y, m, d -> onPicked(y, m, d) },
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun openTimePicker(onPicked: (Int, Int) -> Unit) {
        val cal = Calendar.getInstance()
        TimePickerDialog(requireContext(),
            { _, h, mi -> onPicked(h, mi) },
            cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true
        ).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        lisMateriasListener?.let { materiasRef.removeEventListener(it) }
        lisActividadesListener?.let { actividadesRef.removeEventListener(it) }
        _binding = null
    }
}
