package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WorkspaceMemberEntity::class,
        ContactEntity::class,
        ContactLabelEntity::class,
        InteractionEntity::class,
        ReminderEntity::class,
        DismissedDuplicateEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class KinbookDatabase : RoomDatabase() {
    abstract fun kinbookDao(): KinbookDao

    companion object {
        @Volatile
        private var instance: KinbookDatabase? = null

        fun getInstance(context: Context): KinbookDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KinbookDatabase::class.java,
                    "kinbook.db",
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
    }
}
