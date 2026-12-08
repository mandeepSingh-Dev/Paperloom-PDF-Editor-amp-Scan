/**
 * Starts Paperloom's configured Firebase release services after the default Firebase app is available.
 */
package com.paperloom.pdf.firebase

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.paperloom.pdf.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Installs App Check before starting the app's Remote Config and messaging clients.
 *
 * @param context app context used to find the default Firebase app.
 * @param remoteConfig client for release flags.
 * @param topicUpdates reconciles optional notification subscriptions.
 */
internal class PaperloomFirebase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val remoteConfig: PaperloomRemoteConfig,
    private val topicUpdates: TopicUpdates
) {
    /** Starts Firebase services on a configured release. */
    fun start() {
        if (!firebaseServicesAvailable(context)) return
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
        remoteConfig.start()
        topicUpdates.start()
    }
}

/** Returns whether [context] belongs to a release configured for Firebase services. */
internal fun firebaseServicesAvailable(context: Context): Boolean =
    BuildConfig.FIREBASE_SERVICES_ENABLED && FirebaseApp.getApps(context).any { it.name == FirebaseApp.DEFAULT_APP_NAME }
