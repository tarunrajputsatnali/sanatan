package org.sanatan.app

/**
 * The app's Google Play page, the only place it is offered from; "Share app" sends this. It opens once the
 * app is published under this package name.
 */
const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
