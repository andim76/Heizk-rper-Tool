package de.andim76.heizkortool

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import de.andim76.heizkortool.data.Heizkoerper
import de.andim76.heizkortool.databinding.ItemHeizkoerperBinding
import java.io.File

class HeizkoerperAdapter(
    private val onItemClick: (Heizkoerper) -> Unit,
    private val onItemLongClick: (Heizkoerper) -> Unit
) : ListAdapter<Heizkoerper, HeizkoerperAdapter.VH>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemHeizkoerperBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position))

    inner class VH(private val b: ItemHeizkoerperBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: Heizkoerper) {
            b.tvLocation.text = "${item.geschoss} – ${item.raum}"
            b.tvType.text = item.typ.ifEmpty { "Typ nicht angegeben" }
            val masze = if (item.breite > 0 || item.hoehe > 0 || item.tiefe > 0)
                "B ${item.breite} × H ${item.hoehe} × T ${item.tiefe} cm"
            else ""
            b.tvSize.text = masze

            val photoFile = item.bildPfad?.let { File(it) }
            if (photoFile != null && photoFile.exists()) {
                Glide.with(b.ivThumb)
                    .load(photoFile)
                    .centerCrop()
                    .placeholder(R.drawable.ic_radiator_placeholder)
                    .into(b.ivThumb)
            } else {
                b.ivThumb.setImageResource(R.drawable.ic_radiator_placeholder)
            }

            b.root.setOnClickListener { onItemClick(item) }
            b.root.setOnLongClickListener { onItemLongClick(item); true }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Heizkoerper>() {
            override fun areItemsTheSame(a: Heizkoerper, b: Heizkoerper) = a.id == b.id
            override fun areContentsTheSame(a: Heizkoerper, b: Heizkoerper) = a == b
        }
    }
}
