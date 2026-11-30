package com.devekene.zapapply.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@Database(
    entities = [MasterProfileEntity::class, TrackedApplicationEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ZapApplyDatabase : RoomDatabase() {
    abstract fun zapApplyDao(): ZapApplyDao

    companion object {
        @Volatile
        private var INSTANCE: ZapApplyDatabase? = null

        val moshi: Moshi by lazy {
            Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
        }

        fun getInstance(context: Context): ZapApplyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ZapApplyDatabase::class.java,
                    "zap_apply_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
