package ru.deltadelete.fastikvpn.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import ru.deltadelete.fastikvpn.database.AppDatabase
import ru.deltadelete.fastikvpn.database.dao.RoutingProfileDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "app_database.db"
        ).build()
    }

    @Provides
    fun provideRoutingProfileDao(db: AppDatabase): RoutingProfileDao {
        return db.routingProfileDao()
    }
}