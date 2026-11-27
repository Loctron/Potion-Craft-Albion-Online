package com.example.potioncalc

import android.app.Application
import android.content.Context
import androidx.room.Room
import com.example.potioncalc.data.asset.AssetDataSource
import com.example.potioncalc.data.db.AppDatabase
import com.example.potioncalc.data.db.MIGRATION_1_2
import com.example.potioncalc.data.db.MIGRATION_2_3
import com.example.potioncalc.data.net.MarketApiClient
import com.example.potioncalc.data.repo.MarketRepositoryImpl
import com.example.potioncalc.domain.repo.MarketRepository
import com.example.potioncalc.data.prefs.SettingsDataStore
import com.example.potioncalc.data.repo.CatalogRepositoryImpl
import com.example.potioncalc.data.repo.PriceRepositoryImpl
import com.example.potioncalc.domain.repo.CatalogRepository
import com.example.potioncalc.domain.repo.PriceRepository
import com.example.potioncalc.domain.repo.SettingsRepository

/** Ручное внедрение зависимостей (проект небольшой, Hilt не нужен). */
class AppContainer(context: Context) {
    private val db = Room.databaseBuilder(context, AppDatabase::class.java, "potioncalc.db")
        .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
        .fallbackToDestructiveMigration()
        .build()
    private val settingsStore = SettingsDataStore(context)

    val catalog: CatalogRepository = CatalogRepositoryImpl(AssetDataSource(context))
    val prices: PriceRepository = PriceRepositoryImpl(db.userPriceDao())
    val market: MarketRepository = MarketRepositoryImpl(db.marketPriceDao(), db.marketHistoryDao(), MarketApiClient())
    val settings: SettingsRepository = settingsStore
    val settingsCorrupted = settingsStore.corrupted
}

class PotionCalcApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
