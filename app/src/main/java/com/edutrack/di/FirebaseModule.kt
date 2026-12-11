package com.edutrack.di

import com.edutrack.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth {
        return FirebaseAuth.getInstance().apply {
            if (BuildConfig.USE_FIREBASE_EMULATORS) {
                useEmulator(BuildConfig.FIREBASE_EMULATOR_HOST, 9099)
            }
        }
    }

    @Provides
    @Singleton
    fun provideFirebaseFirestore(): FirebaseFirestore {
        return FirebaseFirestore.getInstance().apply {
            if (BuildConfig.USE_FIREBASE_EMULATORS) {
                useEmulator(BuildConfig.FIREBASE_EMULATOR_HOST, 8080)
            }
        }
    }

    @Provides
    @Singleton
    fun provideFirebaseFunctions(): FirebaseFunctions {
        return FirebaseFunctions.getInstance("us-central1").apply {
            if (BuildConfig.USE_FIREBASE_EMULATORS) {
                useEmulator(BuildConfig.FIREBASE_EMULATOR_HOST, 5001)
            }
        }
    }
}
