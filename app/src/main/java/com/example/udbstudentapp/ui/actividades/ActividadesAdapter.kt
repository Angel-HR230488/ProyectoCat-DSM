package com.example.udbstudentapp.ui.actividades

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.udbstudentapp.data.model.Actividad
import com.example.udbstudentapp.data.model.Materia
import com.example.udbstudentapp.databinding.ItemActividadBinding
import com.example.udbstudentapp.databinding.ItemMateriaHeaderBinding

sealed class ActRow {
    data class MateriaHeader(
        val materia: Materia,
        val promedio: Double,
        val resumen: String,
        val expanded: Boolean
    ) : ActRow()
    data class ActividadRow(val actividad: Actividad) : ActRow()
}

class ActividadesAdapter(
    private val items: MutableList<ActRow>,
    private val onEditActividad: (Actividad) -> Unit,
    private val onToggleCompletada: (Actividad, Boolean) -> Unit,
    private val onHeaderClick: (materiaId: String) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_HEADER = 0
        private const val TYPE_ACTIVIDAD = 1
    }

    override fun getItemViewType(position: Int): Int = when (items[position]) {
        is ActRow.MateriaHeader -> TYPE_HEADER
        is ActRow.ActividadRow -> TYPE_ACTIVIDAD
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inf = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            HeaderVH(ItemMateriaHeaderBinding.inflate(inf, parent, false))
        } else {
            ActVH(ItemActividadBinding.inflate(inf, parent, false))
        }
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = items[position]) {
            is ActRow.MateriaHeader -> (holder as HeaderVH).bind(row)
            is ActRow.ActividadRow -> (holder as ActVH).bind(row.actividad)
        }
    }

    fun getActividadAt(pos: Int): Actividad? =
        (items.getOrNull(pos) as? ActRow.ActividadRow)?.actividad

    inner class HeaderVH(private val b: ItemMateriaHeaderBinding) :
        RecyclerView.ViewHolder(b.root) {
        fun bind(row: ActRow.MateriaHeader) {
            b.tvMateria.text = row.materia.nombre
            b.tvPromedio.text = String.format("%.1f", row.promedio)
            b.tvResumen.text = row.resumen

            b.ivExpand.rotation = if (row.expanded) 0f else -90f

            b.rootHeader.setOnClickListener {
                onHeaderClick(row.materia.id)
            }
        }
    }

    inner class ActVH(private val b: ItemActividadBinding) :
        RecyclerView.ViewHolder(b.root) {
        fun bind(a: Actividad) {
            b.tvTituloAct.text = a.titulo
            val fecha = a.fecha.takeIf { it.isNotBlank() } ?: "Sin fecha"
            val hora = a.hora.takeIf { it.isNotBlank() }?.let { ", $it" } ?: ""
            b.tvFechaHora.text = fecha + hora
            b.tvPorcentaje.text = "${a.porcentaje.toInt()} %"
            b.chkCompletada.isChecked = a.completada

            b.chkCompletada.setOnCheckedChangeListener { _, checked ->
                onToggleCompletada(a, checked)
            }
            b.btnEditar.setOnClickListener { onEditActividad(a) }
        }
    }
}
