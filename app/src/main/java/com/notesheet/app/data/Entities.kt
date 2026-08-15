package com.notesheet.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sheets")
data class SheetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "columns")
data class ColumnEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sheetId: Long,
    val name: String,
    val position: Int
)

@Entity(tableName = "rows")
data class RowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sheetId: Long,
    val position: Int
)

@Entity(tableName = "cells", primaryKeys = ["rowId", "columnId"])
data class CellEntity(
    val rowId: Long,
    val columnId: Long,
    val value: String = ""
)
