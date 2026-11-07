package com.uit.vocabbuilder.data.local.database

import com.uit.vocabbuilder.data.local.dao.WordDao
import com.uit.vocabbuilder.data.local.entity.SavedWord
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [SavedWord::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "vocab.db").build()
    }
}
