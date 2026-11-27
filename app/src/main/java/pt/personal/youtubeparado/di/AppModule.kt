package pt.personal.youtubeparado.di

import android.content.Context
import androidx.room.Room
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import okhttp3.OkHttpClient
import pt.personal.youtubeparado.data.local.AppDatabase
import pt.personal.youtubeparado.data.local.dao.QueueDao
import pt.personal.youtubeparado.data.local.dao.RecentDao
import pt.personal.youtubeparado.data.local.dao.SavedMediaDao
import pt.personal.youtubeparado.data.remote.YouTubeApi
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideMoshi(): Moshi =
        Moshi
            .Builder()
            .add(KotlinJsonAdapterFactory())
            .build()

    @Provides
    @Singleton
    fun provideOkHttp(): OkHttpClient = OkHttpClient.Builder().build()

    @Provides
    @Singleton
    fun provideYouTubeApi(moshi: Moshi, client: OkHttpClient): YouTubeApi =
        Retrofit
            .Builder()
            .baseUrl("https://www.googleapis.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(YouTubeApi::class.java)

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): AppDatabase =
        Room
            .databaseBuilder(context, AppDatabase::class.java, "youtube_parado.db")
            .addMigrations(AppDatabase.MIGRATION_2_3)
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideQueueDao(db: AppDatabase): QueueDao = db.queueDao()

    @Provides
    fun provideRecentDao(db: AppDatabase): RecentDao = db.recentDao()

    @Provides
    fun provideSavedMediaDao(db: AppDatabase): SavedMediaDao = db.savedMediaDao()
}
