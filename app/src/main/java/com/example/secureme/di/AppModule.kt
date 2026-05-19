package com.example.secureme.di

import android.content.Context
import com.example.secureme.data.local.SecureDataStore
import com.example.secureme.data.repository.AuthRepositoryImpl
import com.example.secureme.data.repository.UserRepositoryImpl
import com.example.secureme.domain.repository.AuthRepository
import com.example.secureme.domain.repository.UserRepository
import com.example.secureme.data.repository.LocationRepositoryImpl
import com.example.secureme.domain.repository.LocationRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.database.FirebaseDatabase
import com.example.secureme.data.local.LocationDataStoreManager
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides
    @Singleton
    fun provideFirebaseFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

    @Provides
    @Singleton
    fun provideSecureDataStore(@ApplicationContext context: Context): SecureDataStore {
        return SecureDataStore(context)
    }

    @Provides
    @Singleton
    fun provideAuthRepository(auth: FirebaseAuth): AuthRepository {
        return AuthRepositoryImpl(auth)
    }

    @Provides
    @Singleton
    fun provideUserRepository(firestore: FirebaseFirestore): UserRepository {
        return UserRepositoryImpl(firestore)
    }

    @Provides
    @Singleton
    fun provideFirebaseDatabase(): FirebaseDatabase = FirebaseDatabase.getInstance()

    @Provides
    @Singleton
    fun provideLocationRepository(
        database: FirebaseDatabase,
        dataStoreManager: LocationDataStoreManager
    ): LocationRepository {
        return LocationRepositoryImpl(database, dataStoreManager)
    }

    @Provides
    @Singleton
    fun provideFusedLocationProviderClient(@ApplicationContext context: Context): FusedLocationProviderClient {
        return LocationServices.getFusedLocationProviderClient(context)
    }
}
