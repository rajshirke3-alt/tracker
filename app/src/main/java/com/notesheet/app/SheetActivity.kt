package com.notesheet.app

import android.content.Context
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.Editable
import android.text.TextWatcher
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.EditText
import android.widget.TableRow
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.notesheet.app.data.AppDatabase
import com.notesheet.app.data.CellEntity
import com.notesheet.app.data.ColumnEntity
import com.notesheet.app.data.RowEntity
import com.notesheet.app.databinding.ActivitySheetBinding
import com.notesheet.app.print.GridPrintAdapter
import kotlinx.coroutines.launch

class SheetActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySheetBinding
    private lateinit var db: AppDatabase
    private var sheetId: Long = -1
    private var sheetName: String = "Sheet"

    private var columns: List<ColumnEntity> = emptyList()
    private var rows: List<RowEntity> = emptyList()
    private var cellMap: MutableMap<Pair<Long, Long>, String> = mutableMapOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySheetBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = AppDatabase.getInstance(this)
        sheetId = intent.getLongExtra("sheetId", -1)
        sheetName = intent.getStringExtra("sheetName") ?: "Sheet"

        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = sheetName
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.searchBox.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterRows(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.fabAddRow.setOnClickListener { addRow() }

        loadData()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_sheet, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_add_column -> { showAddColumnDialog(); true }
            R.id.action_print -> { printSheet(); true }
            R.id.action_rename_sheet -> { showRenameSheetDialog(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun loadData() {
        lifecycleScope.launch {
            columns = db.sheetDao().getColumns(sheetId)
            rows = db.sheetDao().getRows(sheetId)
            val cells = db.sheetDao().getCellsForSheet(sheetId)
            cellMap = cells.associate { (it.rowId to it.columnId) to it.value }.toMutableMap()

            if (columns.isEmpty()) {
                val defaultNames = listOf("Name", "Details", "Date")
                defaultNames.forEachIndexed { index, name ->
                    db.sheetDao().insertColumn(ColumnEntity(sheetId = sheetId, name = name, position = index))
                }
                columns = db.sheetDao().getColumns(sheetId)
            }

            if (rows.isEmpty()) {
                db.sheetDao().insertRow(RowEntity(sheetId = sheetId, position = 0))
                rows = db.sheetDao().getRows(sheetId)
            }

            buildTable()
        }
    }

    private fun buildTable() {
        binding.table.removeAllViews()

        val headerRow = TableRow(this)
        columns.forEach { col ->
            val tv = TextView(this)
            tv.text = col.name
            tv.setPadding(28, 20, 28, 20)
            tv.minWidth = 280
            tv.setTypeface(null, android.graphics.Typeface.BOLD)
            tv.setOnClickListener { showColumnOptionsDialog(col) }
            headerRow.addView(tv)
        }
        val addColHeader = TextView(this)
        addColHeader.text = "+ Column"
        addColHeader.setPadding(28, 20, 28, 20)
        addColHeader.setTypeface(null, android.graphics.Typeface.BOLD)
        addColHeader.setOnClickListener { showAddColumnDialog() }
        headerRow.addView(addColHeader)
        binding.table.addView(headerRow)

        rows.forEach { row ->
            val tableRow = TableRow(this)
            tableRow.tag = row.id
            columns.forEach { col ->
                val et = EditText(this)
                et.setText(cellMap[row.id to col.id] ?: "")
                et.minWidth = 280
                et.setPadding(24, 16, 24, 16)
                et.isSingleLine = true
                et.setBackgroundResource(android.R.drawable.edit_text)
                et.addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                    override fun afterTextChanged(s: Editable?) {
                        val value = s?.toString().orEmpty()
                        cellMap[row.id to col.id] = value
                        saveCell(row.id, col.id, value)
                    }
                })
                tableRow.addView(et)
            }
            val deleteBtn = TextView(this)
            deleteBtn.text = "✕"
            deleteBtn.setPadding(28, 20, 28, 20)
            deleteBtn.setOnClickListener { confirmDeleteRow(row) }
            tableRow.addView(deleteBtn)
            binding.table.addView(tableRow)
        }
    }

    private fun saveCell(rowId: Long, columnId: Long, value: String) {
        lifecycleScope.launch {
            db.sheetDao().upsertCell(CellEntity(rowId = rowId, columnId = columnId, value = value))
        }
    }

    private fun addRow() {
        lifecycleScope.launch {
            db.sheetDao().insertRow(RowEntity(sheetId = sheetId, position = rows.size))
            rows = db.sheetDao().getRows(sheetId)
            buildTable()
        }
    }

    private fun confirmDeleteRow(row: RowEntity) {
        AlertDialog.Builder(this)
            .setTitle("Delete Row")
            .setMessage("Delete this record?")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    db.sheetDao().deleteCellsForRow(row.id)
                    db.sheetDao().deleteRow(row.id)
                    rows = db.sheetDao().getRows(sheetId)
                    buildTable()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showAddColumnDialog() {
        val input = EditText(this)
        input.hint = "Column name"
        AlertDialog.Builder(this)
            .setTitle("Add Column")
            .setView(input)
            .setPositiveButton("Add") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    lifecycleScope.launch {
                        db.sheetDao().insertColumn(ColumnEntity(sheetId = sheetId, name = name, position = columns.size))
                        columns = db.sheetDao().getColumns(sheetId)
                        buildTable()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showColumnOptionsDialog(col: ColumnEntity) {
        val options = arrayOf("Rename Column", "Delete Column")
        AlertDialog.Builder(this)
            .setTitle(col.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showRenameColumnDialog(col)
                    1 -> confirmDeleteColumn(col)
                }
            }
            .show()
    }

    private fun showRenameColumnDialog(col: ColumnEntity) {
        val input = EditText(this)
        input.setText(col.name)
        AlertDialog.Builder(this)
            .setTitle("Rename Column")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    lifecycleScope.launch {
                        db.sheetDao().renameColumn(col.id, name)
                        columns = db.sheetDao().getColumns(sheetId)
                        buildTable()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmDeleteColumn(col: ColumnEntity) {
        if (columns.size <= 1) {
            AlertDialog.Builder(this)
                .setMessage("A sheet needs at least one column.")
                .setPositiveButton("OK", null)
                .show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Delete Column")
            .setMessage("Delete column \"${col.name}\" and its data?")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    db.sheetDao().deleteCellsForColumn(col.id)
                    db.sheetDao().deleteColumn(col.id)
                    columns = db.sheetDao().getColumns(sheetId)
                    buildTable()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showRenameSheetDialog() {
        val input = EditText(this)
        input.setText(sheetName)
        AlertDialog.Builder(this)
            .setTitle("Rename Sheet")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    lifecycleScope.launch {
                        db.sheetDao().renameSheet(sheetId, name)
                        sheetName = name
                        supportActionBar?.title = name
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun filterRows(query: String) {
        val q = query.trim().lowercase()
        for (i in 1 until binding.table.childCount) {
            val tableRow = binding.table.getChildAt(i) as TableRow
            if (q.isEmpty()) {
                tableRow.visibility = View.VISIBLE
                continue
            }
            var match = false
            for (j in 0 until tableRow.childCount - 1) {
                val child = tableRow.getChildAt(j)
                if (child is EditText && child.text.toString().lowercase().contains(q)) {
                    match = true
                    break
                }
            }
            tableRow.visibility = if (match) View.VISIBLE else View.GONE
        }
    }

    private fun printSheet() {
        val printManager = getSystemService(Context.PRINT_SERVICE) as PrintManager
        val columnNames = columns.map { it.name }
        val rowData = rows.map { row -> columns.map { col -> cellMap[row.id to col.id] ?: "" } }
        val adapter = GridPrintAdapter(this, sheetName, columnNames, rowData)
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .build()
        printManager.print("$sheetName - NoteSheet", adapter, attributes)
    }
}
