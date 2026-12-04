package be.vives.optijd

import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug builds: the debug provider prints a token in Logcat ("DebugAppCheckProvider") that is
 * registered in the Firebase console (README). This file only exists in the debug source set,
 * because the debug provider library is a debugImplementation dependency.
 */
fun appCheckProviderFactory(): AppCheckProviderFactory = DebugAppCheckProviderFactory.getInstance()
