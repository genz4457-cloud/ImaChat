package com.example.features.auth

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise

data class DemoAccount(
    val id: String,
    val displayName: String,
    val username: String,
    val email: String,
    val password: String,
    val bio: String,
    val roleLabel: String,
    val gradientColors: List<Color>
)

object DemoAccountCatalog {
    private const val DEMO_SECRET = "ImaChatDemo2026!"

    val accounts: List<DemoAccount> = listOf(
        DemoAccount(
            id = "elif",
            displayName = "Elif Yılmaz",
            username = "elif.imachat",
            email = "elif.demo@imachat.app",
            password = DEMO_SECRET,
            bio = "Fotoğrafçılık, tasarım ve seyahat tutkunuyum ✨",
            roleLabel = "Tasarım",
            gradientColors = listOf(PrimaryBlue, Turquoise)
        ),
        DemoAccount(
            id = "kerem",
            displayName = "Kerem Demir",
            username = "kerem.imachat",
            email = "kerem.demo@imachat.app",
            password = DEMO_SECRET,
            bio = "Yazılım geliştirici & kahve bağımlısı ☕",
            roleLabel = "Geliştirici",
            gradientColors = listOf(Turquoise, PurpleAccent)
        ),
        DemoAccount(
            id = "zeynep",
            displayName = "Zeynep Kaya",
            username = "zeynep.imachat",
            email = "zeynep.demo@imachat.app",
            password = DEMO_SECRET,
            bio = "Müzik, kitaplar ve günlük hikâyeler 🎧",
            roleLabel = "Üretici",
            gradientColors = listOf(PurpleAccent, Color(0xFFE056FD))
        )
    )
}
