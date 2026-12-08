package org.sanatan.app

/**
 * Where the app is downloaded from, used by "Share app" and as the default Update button target.
 * Placeholder until the app is on the Play Store: change this one line then.
 */
const val APP_DOWNLOAD_URL = "https://github.com/tarunrajputsatnali/sanatan/releases/download/app-v1-latest/sanatan.apk"

/**
 * Small JSON file read on launch to learn the minimum supported version (see README, "Forcing an update").
 * It is served from the main branch, so it takes effect once the app code is merged there.
 */
const val VERSION_CONFIG_URL = "https://raw.githubusercontent.com/tarunrajputsatnali/sanatan/main/app-config.json"
