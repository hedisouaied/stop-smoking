package com.stopsmoking.app.core.design

import androidx.compose.runtime.saveable.Saver

/** Saves an enum by name: only Android can store the enum itself. */
inline fun <reified T : Enum<T>> enumSaver(): Saver<T, String> = Saver({ it.name }, { enumValueOf<T>(it) })
