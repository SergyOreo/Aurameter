package com.example.holamundo2026.ui.historial

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.holamundo2026.R
import com.example.holamundo2026.models.HistorialAura

class HistorialAdapter(
    private var listaHistorial: List<HistorialAura>
) : RecyclerView.Adapter<HistorialAdapter.HistorialViewHolder>() {

    class HistorialViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val txtIconoTipo: TextView = itemView.findViewById(R.id.txtIconoTipo)
        val txtTipoYDescripcion: TextView = itemView.findViewById(R.id.txtTipoYDescripcion)
        val txtFecha: TextView = itemView.findViewById(R.id.txtFecha)
        val txtSaldoResultante: TextView = itemView.findViewById(R.id.txtSaldoResultante)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistorialViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_historial, parent, false)
        return HistorialViewHolder(view)
    }

    override fun onBindViewHolder(holder: HistorialViewHolder, position: Int) {
        val item = listaHistorial[position]

        val icono = when (item.tipo.uppercase()) {
            "GANANCIA" -> "🟢"
            "PÉRDIDA" -> "🔴"
            else -> "⚪"
        }

        holder.txtIconoTipo.text = icono
        holder.txtTipoYDescripcion.text = "[${item.tipo}] ${item.descripcion}"
        holder.txtFecha.text = item.fecha
        holder.txtSaldoResultante.text = "✨ ${String.format("%,d", item.saldoResultante)}"
    }

    override fun getItemCount(): Int = listaHistorial.size

    fun actualizarLista(nuevaLista: List<HistorialAura>) {
        listaHistorial = nuevaLista
        notifyDataSetChanged()
    }
}
