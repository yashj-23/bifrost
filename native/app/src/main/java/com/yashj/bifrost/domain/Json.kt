package com.yashj.bifrost.domain

import kotlinx.serialization.json.Json

/** The one JSON setup for the document, backups and snapshots: unknown keys ignored, every field written. */
val AppJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = true
}
