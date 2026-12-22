package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TradeEntity::class,
        StrategyEntity::class,
        BookmarkEntity::class,
        DailyNoteEntity::class,
        ChallengeEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class TradeSutraDatabase : RoomDatabase() {
    abstract fun tradeDao(): TradeDao
    abstract fun strategyDao(): StrategyDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun dailyNoteDao(): DailyNoteDao
    abstract fun challengeDao(): ChallengeDao

    companion object {
        @Volatile
        private var INSTANCE: TradeSutraDatabase? = null

        fun getInstance(context: Context): TradeSutraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TradeSutraDatabase::class.java,
                    "tradesutra_local.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
