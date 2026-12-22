package com.voluntariado.app

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.voluntariado.app.databinding.ItemConvocatoriaBinding

class ConvocatoriaAdapter(
    private var lista: List<Convocatoria>,
    private val onItemClick: (Convocatoria) -> Unit
) : RecyclerView.Adapter<ConvocatoriaAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemConvocatoriaBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemConvocatoriaBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = lista[position]
        with(holder.binding) {
            tvItemTitulo.text = item.titulo
            tvItemOrg.text = "${item.organizacion} • ${item.categoria}"
            tvItemInfo.text = "${item.ubicacion.ciudad}, ${item.ubicacion.estado} • " +
                    "Cupo: ${item.voluntariosRegistrados}/${item.voluntariosRequeridos} • ${item.estado}"
            root.setOnClickListener { onItemClick(item) }
        }
    }

    override fun getItemCount(): Int = lista.size

    fun actualizarDatos(nuevaLista: List<Convocatoria>) {
        lista = nuevaLista
        notifyDataSetChanged()
    }
}