package com.notesheet.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface SheetDao {

    @Query("SELECT * FROM sheets ORDER BY createdAt DESC")
    suspend fun getSheets(): List<SheetEntity>

    @Insert
    suspend fun insertSheet(sheet: SheetEntity): Long

    @Query("DELETE FROM sheets WHERE id = :sheetId")
    suspend fun deleteSheet(sheetId: Long)

    @Query("UPDATE sheets SET name = :name WHERE id = :sheetId")
    suspend fun renameSheet(sheetId: Long, name: String)

    @Query("SELECT * FROM columns WHERE sheetId = :sheetId ORDER BY position ASC")
    suspend fun getColumns(sheetId: Long): List<ColumnEntity>

    @Insert
    suspend fun insertColumn(column: ColumnEntity): Long

    @Query("DELETE FROM columns WHERE id = :columnId")
    suspend fun deleteColumn(columnId: Long)

    @Query("UPDATE columns SET name = :name WHERE id = :columnId")
    suspend fun renameColumn(columnId: Long, name: String)

    @Query("SELECT * FROM rows WHERE sheetId = :sheetId ORDER BY position ASC")
    suspend fun getRows(sheetId: Long): List<RowEntity>

    @Insert
    suspend fun insertRow(row: RowEntity): Long

    @Query("DELETE FROM rows WHERE id = :rowId")
    suspend fun deleteRow(rowId: Long)

    @Query("SELECT * FROM cells WHERE rowId IN (SELECT id FROM rows WHERE sheetId = :sheetId)")
    suspend fun getCellsForSheet(sheetId: Long): List<CellEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCell(cell: CellEntity)

    @Query("DELETE FROM cells WHERE columnId = :columnId")
    suspend fun deleteCellsForColumn(columnId: Long)

    @Query("DELETE FROM cells WHERE rowId = :rowId")
    suspend fun deleteCellsForRow(rowId: Long)
}
