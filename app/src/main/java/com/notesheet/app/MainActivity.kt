package com.notesheet.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.notesheet.app.adapter.SheetListAdapter
import com.notesheet.app.data.AppDatabase
import com.notesheet.app.data.SheetEntity
import com.notesheet.app.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: SheetListAdapter
    private lateinit var db: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = AppDatabase.getInstance(this)
        setSupportActionBar(binding.toolbar)

        adapter = SheetListAdapter(
            onClick = { sheet -> openSheet(sheet) },
            onLongClick = { sheet -> confirmDeleteSheet(sheet) }
        )

        binding.recyclerSheets.layoutManager = LinearLayoutManager(this)
        binding.recyclerSheets.adapter = adapter

        binding.fabAddSheet.setOnClickListener { showAddSheetDialog() }

        loadSheets()
    }

    override fun onResume() {
        super.onResume()
        loadSheets()
    }

    private fun loadSheets() {
        lifecycleScope.launch {
            val sheets = db.sheetDao().getSheets()
            adapter.submitList(sheets)
            binding.emptyView.visibility = if (sheets.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun showAddSheetDialog() {
        val input = EditText(this)
        input.hint = "e.g. Contacts, Inventory, Expenses"
        AlertDialog.Builder(this)
            .setTitle("New Sheet")
            .setView(input)
            .setPositiveButton("Create") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    lifecycleScope.launch {
                        val id = db.sheetDao().insertSheet(SheetEntity(name = name))
                        openSheet(SheetEntity(id = id, name = name))
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun openSheet(sheet: SheetEntity) {
        val intent = Intent(this, SheetActivity::class.java)
        intent.putExtra("sheetId", sheet.id)
        intent.putExtra("sheetName", sheet.name)
        startActivity(intent)
    }

    private fun confirmDeleteSheet(sheet: SheetEntity) {
        AlertDialog.Builder(this)
            .setTitle("Delete Sheet")
            .setMessage("Delete \"${sheet.name}\" and all its data? This cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    db.sheetDao().deleteSheet(sheet.id)
                    loadSheets()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
