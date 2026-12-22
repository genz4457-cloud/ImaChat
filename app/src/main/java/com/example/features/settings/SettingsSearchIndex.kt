package com.example.features.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.core.i18n.AppStrings
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.Turquoise
import java.util.Locale

internal enum class SettingsSearchAction {
    CATEGORY,
    LANGUAGE,
    ACCOUNT_SWITCHER,
    ADMIN_PANEL,
    SIGN_OUT
}

internal data class SettingsSearchEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val sectionLabel: String,
    val icon: ImageVector,
    val accentColor: Color,
    val keywords: String,
    val action: SettingsSearchAction,
    val category: SettingsCategory? = null
)

private val TURKISH_LOCALE = Locale.forLanguageTag("tr-TR")

internal fun normalizeSettingsSearch(input: String): String {
    return input
        .trim()
        .lowercase(TURKISH_LOCALE)
        .replace('ç', 'c')
        .replace('ğ', 'g')
        .replace('ı', 'i')
        .replace('İ'.lowercaseChar(), 'i')
        .replace('ö', 'o')
        .replace('ş', 's')
        .replace('ü', 'u')
}

internal fun buildSettingsSearchEntries(
    strings: AppStrings,
    hasAccountSwitcher: Boolean,
    isOfficialAdmin: Boolean
): List<SettingsSearchEntry> = buildList {
    SettingsCategory.entries.forEach { cat ->
        add(
            SettingsSearchEntry(
                id = "cat_${cat.name.lowercase()}",
                title = cat.localizedTitle(strings),
                subtitle = cat.localizedSubtitle(strings),
                sectionLabel = "Kategori",
                icon = cat.icon,
                accentColor = cat.accentColor,
                keywords = "${cat.localizedTitle(strings)} ${cat.localizedSubtitle(strings)}",
                action = SettingsSearchAction.CATEGORY,
                category = cat
            )
        )
    }

    fun item(
        id: String,
        cat: SettingsCategory,
        title: String,
        subtitle: String,
        keywords: String
    ) {
        add(
            SettingsSearchEntry(
                id = id,
                title = title,
                subtitle = subtitle,
                sectionLabel = cat.localizedTitle(strings),
                icon = cat.icon,
                accentColor = cat.accentColor,
                keywords = "$title $subtitle $keywords ${cat.localizedTitle(strings)}",
                action = SettingsSearchAction.CATEGORY,
                category = cat
            )
        )
    }

    // Account
    item("acc_info", SettingsCategory.ACCOUNT, "Hesap Bilgileri", "Kullanıcı adı ve e-posta bilgilerini görüntüle", "profil hesap bilgi username")
    item("acc_username", SettingsCategory.ACCOUNT, "Kullanıcı Adını Değiştir", "Mevcut @kullanıcı adınızı güncelleyin", "nick rumuz username degistir")
    item("acc_email", SettingsCategory.ACCOUNT, "E-posta Değiştir", "Hesabınıza bağlı e-posta adresini güncelleyin", "mail eposta email adres degistir")
    item("acc_password", SettingsCategory.ACCOUNT, "Şifre Değiştir", "Mevcut şifrenizle yeni şifre belirleyin", "parola sifre degistir")
    item("acc_deactivate", SettingsCategory.ACCOUNT, "Hesabı Kapat", "Hesabınızı geçici olarak dondurun", "dondur kapat pasif")
    item("acc_delete", SettingsCategory.ACCOUNT, "Hesabı Kalıcı Olarak Sil", "Hesabınızı ve verilerinizi kalıcı olarak kaldırın", "sil kalici hesap silme")

    // Privacy
    item("priv_private", SettingsCategory.PRIVACY, "Gizli Hesap", "Yeni takipçiler onayınızı bekler", "gizli onay takipci kilit")
    item("priv_who_msg", SettingsCategory.PRIVACY, "Kimler Mesaj Gönderebilir?", "Mesaj alma gizliliğini ayarlayın", "mesaj kimler dm gizlilik")
    item("priv_who_call", SettingsCategory.PRIVACY, "Kimler Arayabilir?", "Size kimlerin sesli arama yapabileceğini seçin", "arama cagri kimler sesli telefon")
    item("priv_last_seen", SettingsCategory.PRIVACY, "Son Görülme", "Son görülme zamanınızı diğer kullanıcılara gösterin", "son gorulme aktiflik zaman")
    item("priv_online", SettingsCategory.PRIVACY, "Çevrimiçi Durumu", "Aktif olduğunuzda durumunuz görünsün", "cevrimici online aktif")
    item("priv_read", SettingsCategory.PRIVACY, "Okundu Bilgisi", "Mavi/turkuaz okundu tikini aç veya kapat", "okundu mavi tik goruldu")
    item("priv_status", SettingsCategory.PRIVACY, "Varsayılan Durum Gizliliği", "Durumlarınızı kimlerin görebileceğini ayarlayın", "durum hikaye gizlilik yakin arkadas")
    item("priv_blocked", SettingsCategory.PRIVACY, "Engellenen Kullanıcılar", "Engellediğiniz kişileri görüntüleyin ve kaldırın", "engel engelli block kaldir")

    // Notifications
    item("notif_sys", SettingsCategory.NOTIFICATIONS, "Sistem Bildirim İzni", "Cihazınızın bildirim iznini yönetin", "izin sistem android bildirim")
    item("notif_msg", SettingsCategory.NOTIFICATIONS, "Mesaj Bildirimleri", "Bireysel sohbetlerden gelen mesajları bildir", "mesaj sohbet bildirim dm")
    item("notif_grp", SettingsCategory.NOTIFICATIONS, "Grup Bildirimleri", "Grup sohbetlerinden gelen mesajları bildir", "grup bildirim")
    item("notif_everyone", SettingsCategory.NOTIFICATIONS, "@herkes Bildirimleri", "Grup sohbetlerinde @herkes yazıldığında bildirim al", "herkes everyone mention etiket bahset bildirim grup")
    item("notif_freq", SettingsCategory.NOTIFICATIONS, "Takip İstekleri Bildirimi", "Gizli hesabınıza gelen takip isteklerini bildir", "takip istek bildirim")
    item("notif_fnew", SettingsCategory.NOTIFICATIONS, "Yeni Takipçiler Bildirimi", "Sizi takip eden yeni kişileri bildir", "yeni takipci bildirim")
    item("notif_status", SettingsCategory.NOTIFICATIONS, "Durum Bildirimleri", "Takip ettiklerinizin durum paylaşımlarını bildir", "durum hikaye bildirim")
    item("notif_like", SettingsCategory.NOTIFICATIONS, "Beğeni ve Yorumlar", "Durum ve gönderi etkileşimlerini bildir", "begeni yorum bildirim kalp")
    item("notif_sound", SettingsCategory.NOTIFICATIONS, "Bildirim Sesi", "Gelen bildirimlerde ses çal", "ses zil bildirim")
    item("notif_vibrate", SettingsCategory.NOTIFICATIONS, "Bildirim Titreşimi", "Gelen bildirimlerde titreşim kullan", "titresim vibrate bildirim")

    // Appearance & Language
    add(
        SettingsSearchEntry(
            id = "lang_picker",
            title = strings.appLanguage,
            subtitle = "Türkçe, İngilizce, Mice ve diğer dil seçenekleri",
            sectionLabel = strings.catAppearance,
            icon = Icons.Rounded.Language,
            accentColor = PrimaryBlue,
            keywords = "${strings.appLanguage} dil language turkce english mice yazi alfabe",
            action = SettingsSearchAction.LANGUAGE
        )
    )
    item("app_theme", SettingsCategory.APPEARANCE, strings.themeSelection, "Açık, Koyu veya Sistem temasını seçin", "tema karanlik aydinlik dark light mod")
    item("app_wallpaper", SettingsCategory.APPEARANCE, strings.chatWallpaper, "Genel sohbet arka plan rengi veya fotoğrafı", "arka plan duvar kagidi renk fotograf wallpaper")
    item("app_font", SettingsCategory.APPEARANCE, strings.fontSize, "Uygulama içi yazı boyutunu ayarlayın", "yazi boyutu font kucuk buyuk olcek")
    item("app_channels", SettingsCategory.APPEARANCE, "Kanallar Bölümünü Gizle", "Alt menüdeki Kanallar sekmesini gizleyin", "kanal kanallar sekme gizle kaldir alt menu")

    // Chat
    item("chat_enter", SettingsCategory.CHAT, "Enter ile Mesaj Gönder", "Klavyedeki gönder tuşu ile mesajı hemen ilet", "enter klavye gonder hizli")
    item("chat_auto_dl", SettingsCategory.CHAT, "Medya Otomatik İndirme", "Fotoğraf ve ses dosyalarını otomatik önbelleğe al", "medya indir otomatik fotograf ses")
    item("chat_backup", SettingsCategory.CHAT, "Sohbet Yedekleme Tercihi", "Mesaj geçmişinizi bulut hesabınızla senkronize tutun", "yedek yedekleme bulut senkron")
    item("chat_archived", SettingsCategory.CHAT, "Arşivlenmiş Sohbetler", "Arşivlediğiniz sohbetlere hızlıca ulaşın", "arsiv arsivlenmis sohbet gizli")

    // Calls
    item("call_who", SettingsCategory.CALLS, "Kimler Beni Arayabilir?", "Arama izinlerini doğrudan düzenleyin", "kimler arama cagri telefon izin")
    item("call_notif", SettingsCategory.CALLS, "Arama Bildirimleri", "Gelen sesli ve görüntülü aramaları ekranda ve zil sesiyle bildir", "arama bildirim zil sesli")
    item("call_speaker", SettingsCategory.CALLS, "Varsayılan Olarak Hoparlör", "Aramalar başladığında sesi otomatik hoparlörden ver", "hoparlor ses ahize dis ses")
    item("call_noise", SettingsCategory.CALLS, "Gürültü Bastırma", "Arka plan seslerini azaltarak konuşma netliğini artır", "gurultu bastirma mikrofon netlik ses")
    item("call_vibrate", SettingsCategory.CALLS, "Aramada Titreşim", "Gelen sesli ve görüntülü aramalarda cihazı titret", "titresim arama vibrate")
    add(
        SettingsSearchEntry(
            id = "call_video_permission",
            title = "Görüntülü Arama (Kamera İzni)",
            subtitle = "Görüntülü görüşme kamera ayarlarını ve iznini yönetin",
            sectionLabel = SettingsCategory.CALLS.localizedTitle(strings),
            icon = Icons.Rounded.Videocam,
            accentColor = PurpleAccent,
            keywords = "goruntulu arama kamera video izin yuz",
            action = SettingsSearchAction.CATEGORY,
            category = SettingsCategory.CALLS
        )
    )

    // Saved
    item("saved_posts", SettingsCategory.SAVED, "Kaydedilen Gönderiler", "Kaydettiğiniz gönderi ve içerikleri görün", "kaydedilen yer imleri bookmark")

    // Security
    item("sec_session", SettingsCategory.SECURITY, "Aktif Oturum", "Bu cihazdaki oturum bilgilerinizi görüntüleyin", "oturum cihaz guvenlik giris")
    item("sec_email_verify", SettingsCategory.SECURITY, "E-posta Doğrulama Durumu", "Doğrulama e-postası gönderin veya durumu kontrol edin", "dogrulama onay mail eposta")
    item("sec_pass", SettingsCategory.SECURITY, "Şifre Güvenliği", "Şifre yenileme bağlantısı ve güvenlik önerileri", "sifre guvenlik parola yenile")

    // Help
    item("help_feedback", SettingsCategory.HELP, "Geri Bildirim / Sorun Bildir", "Öneri, hata veya destek talebi gönderin", "yardim destek sorun geri bildirim hata oneri")
    item("help_policy", SettingsCategory.HELP, "Gizlilik Politikası ve Koşullar", "Kullanım koşulları ve gizlilik bilgilendirmesi", "politika kosul sartlar")

    // About
    item("about_update", SettingsCategory.ABOUT, "Güncellemeleri Kontrol Et", "Yeni İmaChat sürümü olup olmadığını denetleyin", "guncelleme surum versiyon indir hakkinda")
    item("about_info", SettingsCategory.ABOUT, "İmaChat Hakkında", "Kuruluş tarihi, amacı ve uygulama bilgileri", "hakkinda imachat bilgi")

    if (hasAccountSwitcher) {
        add(
            SettingsSearchEntry(
                id = "account_switcher",
                title = "Hesaplar ve Geçiş",
                subtitle = "Kayıtlı hesap değiştir veya yeni hesap ekle",
                sectionLabel = "Hızlı İşlem",
                icon = Icons.Rounded.SwapHoriz,
                accentColor = Turquoise,
                keywords = "hesap degistir gecis yeni hesap ekle coklu hesap",
                action = SettingsSearchAction.ACCOUNT_SWITCHER
            )
        )
    }

    if (isOfficialAdmin) {
        add(
            SettingsSearchEntry(
                id = "imachat_admin",
                title = "@imachat Yönetim Merkezi",
                subtitle = "Bakım modu uyarısı ve uygulama dışı bildirim gönder",
                sectionLabel = "Yönetim",
                icon = Icons.Rounded.AdminPanelSettings,
                accentColor = PrimaryBlue,
                keywords = "yonetim admin bakim modu bildirim gonder sikayet",
                action = SettingsSearchAction.ADMIN_PANEL
            )
        )
    }

    add(
        SettingsSearchEntry(
            id = "sign_out",
            title = strings.signOut,
            subtitle = "Mevcut hesaptan güvenli şekilde çıkış yap",
            sectionLabel = "Oturum",
            icon = Icons.AutoMirrored.Rounded.Logout,
            accentColor = ErrorRed,
            keywords = "${strings.signOut} cikis oturum kapat logout",
            action = SettingsSearchAction.SIGN_OUT
        )
    )
}
