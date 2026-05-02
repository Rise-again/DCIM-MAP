package com.mapphotoapp.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [PhotoEntity::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE photos ADD COLUMN ownerUserId TEXT")
                db.execSQL("ALTER TABLE photos ADD COLUMN remoteId TEXT")
                db.execSQL("ALTER TABLE photos ADD COLUMN syncStatus TEXT NOT NULL DEFAULT 'local'")
                db.execSQL("ALTER TABLE photos ADD COLUMN isLocalOnly INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE photos ADD COLUMN mediaStatus TEXT NOT NULL DEFAULT 'available'")
                db.execSQL("ALTER TABLE photos ADD COLUMN photoHash TEXT")
                db.execSQL("ALTER TABLE photos ADD COLUMN displayName TEXT")
                db.execSQL("ALTER TABLE photos ADD COLUMN sizeBytes INTEGER")
                db.execSQL("DROP INDEX IF EXISTS index_photos_uri")
                db.execSQL("DROP INDEX IF EXISTS index_photos_mediaId")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_photos_ownerUserId_uri ON photos(ownerUserId, uri)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_photos_ownerUserId_mediaId ON photos(ownerUserId, mediaId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_photos_ownerUserId_timestamp ON photos(ownerUserId, timestamp)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_photos_ownerUserId_photoHash ON photos(ownerUserId, photoHash)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "map-photo.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
