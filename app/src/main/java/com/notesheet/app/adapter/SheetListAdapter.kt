package com.notesheet.app.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.notesheet.app.data.SheetEntity
import com.notesheet.app.databinding.ItemSheetBinding

class SheetListAdapter(
    private val onClick: (SheetEntity) -> Unit,
    private val onLongClick: (SheetEntity) -> Unit
) : RecyclerView.Adapter<SheetListAdapter.SheetViewHolder>() {

    private var items: List<SheetEntity> = emptyList()

    fun submitList(newItems: List<SheetEntity>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SheetViewHolder {
        val binding = ItemSheetBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SheetViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SheetViewHolder, position: Int) {
        val sheet = items[position]
        holder.binding.textSheetName.text = sheet.name
        holder.binding.root.setOnClickListener { onClick(sheet) }
        holder.binding.root.setOnLongClickListener {
            onLongClick(sheet)
            true
        }
    }

    override fun getItemCount() = items.size

    class SheetViewHolder(val binding: ItemSheetBinding) : RecyclerView.ViewHolder(binding.root)
}
