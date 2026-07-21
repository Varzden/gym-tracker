package com.example.gymtracker.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

val LocalLanguage = staticCompositionLocalOf { "hr" }

@Composable
fun LanguageProvider(lang: String, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLanguage provides lang) {
        content()
    }
}
