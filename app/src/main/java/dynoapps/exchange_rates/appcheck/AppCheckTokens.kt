package dynoapps.exchange_rates.appcheck

import android.content.Context
import co.touchlab.kermit.Logger
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import dynoapps.exchange_rates.BuildConfig
import java.util.concurrent.TimeUnit

/** The Firebase App Check token the app sends to the rates server, proving it is the genuine app. */
fun interface AppCheckTokens {

    /** The current token, or null if there is none. Blocking: call it off the main thread. */
    fun token(): String?

    companion object {
        /** No App Check: the build has no Firebase app ID. */
        val NONE = AppCheckTokens { null }

        /**
         * Starts Firebase App Check from the build's Firebase settings (gradle.properties), or
         * returns [NONE] if they are empty. Release builds prove themselves with Play Integrity;
         * debug builds with Firebase's debug provider, whose secret they log on first use, to be
         * registered in the Firebase console.
         */
        fun install(context: Context): AppCheckTokens {
            if (BuildConfig.FIREBASE_APP_ID.isBlank() || BuildConfig.FIREBASE_API_KEY.isBlank()) return NONE
            val options = FirebaseOptions.Builder()
                .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .setGcmSenderId(BuildConfig.FIREBASE_PROJECT_NUMBER)
                .build()
            val app = FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(context, options)
            val appCheck = FirebaseAppCheck.getInstance(app)
            appCheck.installAppCheckProviderFactory(providerFactory())
            return FirebaseAppCheckTokens(appCheck)
        }

        private fun providerFactory(): AppCheckProviderFactory =
            if (BuildConfig.DEBUG) {
                // Only debug builds have the debug provider's library.
                Class.forName("com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory")
                    .getMethod("getInstance").invoke(null) as AppCheckProviderFactory
            } else {
                PlayIntegrityAppCheckProviderFactory.getInstance()
            }
    }
}

/** Tokens from Firebase App Check, which caches them and refreshes them before they expire. */
private class FirebaseAppCheckTokens(private val appCheck: FirebaseAppCheck) : AppCheckTokens {

    override fun token(): String? = try {
        Tasks.await(appCheck.getAppCheckToken(false), 5, TimeUnit.SECONDS).token
    } catch (e: Exception) {
        Logger.withTag(TAG).w { "No App Check token: $e" }
        null
    }

    private companion object {
        const val TAG = "AppCheck"
    }
}
