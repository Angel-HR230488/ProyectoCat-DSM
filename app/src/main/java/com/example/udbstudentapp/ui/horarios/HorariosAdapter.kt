package com.example.udbstudentapp.ui.horarios

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.RecyclerView
import com.example.udbstudentapp.data.model.Materia
import com.example.udbstudentapp.databinding.ItemDayHeaderBinding
import com.example.udbstudentapp.databinding.ItemMateriaScheduleBinding


sealed class ScheduleRow {
    data class Day(val nombre: String) : ScheduleRow()
    data class Clase(val materia: Materia) : ScheduleRow()
}

class HorariosAdapter(
    private val items: MutableList<ScheduleRow>,
    private val onClaseClick: (Materia) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val TYPE_DAY = 0
        private const val TYPE_CLASE = 1
    }

    override fun getItemViewType(position: Int): Int =
        when (items[position]) {
            is ScheduleRow.Day -> TYPE_DAY
            is ScheduleRow.Clase -> TYPE_CLASE
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_DAY) {
            val b = ItemDayHeaderBinding.inflate(inflater, parent, false)
            DiaVH(b)
        } else {
            val b = ItemMateriaScheduleBinding.inflate(inflater, parent, false)
            ClaseVH(b)
        }
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is ScheduleRow.Day -> (holder as DiaVH).bind(item)
            is ScheduleRow.Clase -> (holder as ClaseVH).bind(item.materia)
        }
    }


    fun getClaseAt(adapterPos: Int): Materia? =
        (items.getOrNull(adapterPos) as? ScheduleRow.Clase)?.materia

    inner class DiaVH(private val b: ItemDayHeaderBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: ScheduleRow.Day) {
            b.tvDia.text = item.nombre
        }
    }

    inner class ClaseVH(private val b: ItemMateriaScheduleBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(m: Materia) {
            b.tvNombre.text = m.nombre
            val aulaText = if (m.aula.isNotBlank()) " • ${m.aula}" else ""
            b.tvHorarioAula.text = "${m.horaInicio} - ${m.horaFin}$aulaText"
            b.tvProfesor.text = m.profesor

            val base = try { Color.parseColor(m.colorHex) } catch (_: Exception) { Color.parseColor("#EEF2FF") }
            b.card.setCardBackgroundColor(ColorUtils.setAlphaComponent(base, 255))
            val darker = run {
                val hsl = FloatArray(3); ColorUtils.colorToHSL(base, hsl); hsl[2] = (hsl[2]-0.15f).coerceIn(0f,1f)
                ColorUtils.HSLToColor(hsl)
            }
            b.barraColor.setBackgroundColor(darker)


            b.card.setOnClickListener { onClaseClick(m) }
        }
    }
}
