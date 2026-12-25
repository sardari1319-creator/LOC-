package com.example.util

enum class AppLanguage {
    PUNJABI,
    ENGLISH
}

/**
 * Lightweight bilingual UI text helper defaulting to Punjabi (Gurmukhi)
 * with instant English switching.
 */
object AppStrings {
    fun t(lang: AppLanguage, pa: String, en: String): String =
        if (lang == AppLanguage.PUNJABI) pa else en

    fun appName(lang: AppLanguage) = t(lang, "LocVault", "LocVault")
    fun welcomeTagline(lang: AppLanguage) = t(
        lang,
        "ਸੁਰੱਖਿਅਤ ਫੋਟੋ, ਵੀਡੀਓ, ਆਡੀਓ ਤੇ ਲੋਕੇਸ਼ਨ ਵਾਲਟ",
        "Secure Photo, Video, Audio & Location Vault"
    )
    fun welcomeSubtitle(lang: AppLanguage) = t(
        lang,
        "ਲੋਕੇਸ਼ਨ ਦੇਖੋ, Botim ਜਾਂ e& money ਰਾਹੀਂ ਪੇ ਕਰੋ, ਸਕ੍ਰੀਨਸ਼ਾਟ ਅਪਲੋਡ ਕਰੋ ਅਤੇ ਮਨਜ਼ੂਰੀ ਮਿਲਣ 'ਤੇ ਪੂਰਾ ਮੀਡੀਆ ਤੇ ਮੈਪ ਖੋਲ੍ਹੋ।",
        "View location name, pay via Botim or e& money, upload your screenshot, and unlock full media & map after approval."
    )
    fun signInWithGoogle(lang: AppLanguage) = t(lang, "Google ਨਾਲ ਸਾਈਨ ਇਨ ਕਰੋ", "Sign in with Google")
    fun completeProfile(lang: AppLanguage) = t(lang, "ਆਪਣਾ ਅਕਾਊਂਟ ਬਣਾਓ", "Create Your Account")
    fun fullName(lang: AppLanguage) = t(lang, "ਪੂਰਾ ਨਾਮ", "Full Name")
    fun phoneNumber(lang: AppLanguage) = t(lang, "ਫ਼ੋਨ ਨੰਬਰ", "Phone Number")
    fun inviteCodeOptional(lang: AppLanguage) = t(lang, "ਇਨਵਾਈਟ ਕੋਡ (ਜੇ ਹੈ)", "Invite Code (optional)")
    fun saveAndContinue(lang: AppLanguage) = t(lang, "ਅਕਾਊਂਟ ਸੇਵ ਕਰੋ ਤੇ ਅੱਗੇ ਵਧੋ", "Save & Continue")

    // Tabs
    fun tabItems(lang: AppLanguage) = t(lang, "ਲੋਕੇਸ਼ਨਾਂ", "Items")
    fun tabApprovals(lang: AppLanguage) = t(lang, "ਮਨਜ਼ੂਰੀਆਂ", "Approvals")
    fun tabUsers(lang: AppLanguage) = t(lang, "ਯੂਜ਼ਰ", "Users")
    fun tabPayment(lang: AppLanguage) = t(lang, "ਪੇਮੈਂਟ", "Pay Info")
    fun tabMyVault(lang: AppLanguage) = t(lang, "ਮੇਰਾ ਵਾਲਟ", "Vault")
    fun tabMyRequests(lang: AppLanguage) = t(lang, "ਪੇਮੈਂਟਸ", "Payments")
    fun tabProfile(lang: AppLanguage) = t(lang, "ਅਕਾਊਂਟ", "Account")

    // Status
    fun locked(lang: AppLanguage) = t(lang, "ਲੌਕ ਕੀਤਾ", "Locked")
    fun unlocked(lang: AppLanguage) = t(lang, "ਖੁੱਲ੍ਹਾ ਹੈ", "Unlocked")
    fun pending(lang: AppLanguage) = t(lang, "ਮਨਜ਼ੂਰੀ ਬਾਕੀ", "Pending")
    fun approved(lang: AppLanguage) = t(lang, "ਮਨਜ਼ੂਰ", "Approved")
    fun rejected(lang: AppLanguage) = t(lang, "ਰੱਦ", "Rejected")

    // Actions
    fun pay(lang: AppLanguage) = t(lang, "ਪੇ", "Pay")
    fun payNow(lang: AppLanguage) = t(lang, "ਪੇ ਕਰੋ", "Pay Now")
    fun openVault(lang: AppLanguage) = t(lang, "ਖੋਲ੍ਹੋ (ਫੋਟੋ • ਵੀਡੀਓ • ਆਡੀਓ)", "Open Vault")
    fun copyUrl(lang: AppLanguage) = t(lang, "ਲੋਕੇਸ਼ਨ URL ਕਾਪੀ", "Copy Location URL")
    fun urlCopied(lang: AppLanguage) = t(lang, "URL ਕਾਪੀ ਹੋ ਗਿਆ!", "Location URL copied!")
    fun numberCopied(lang: AppLanguage) = t(lang, "ਨੰਬਰ ਕਾਪੀ ਹੋ ਗਿਆ!", "Number copied!")
    fun openMap(lang: AppLanguage) = t(lang, "ਮੈਪ ਖੋਲ੍ਹੋ", "Open Map")
    fun uploadScreenshot(lang: AppLanguage) = t(lang, "ਅਪਲੋਡ ਸਕ੍ਰੀਨਸ਼ਾਟ", "Upload Screenshot")
    fun submitProof(lang: AppLanguage) = t(lang, "ਸਕ੍ਰੀਨਸ਼ਾਟ ਭੇਜੋ", "Submit Screenshot")
    fun reuploadScreenshot(lang: AppLanguage) = t(lang, "ਦੁਬਾਰਾ ਸਕ੍ਰੀਨਸ਼ਾਟ ਭੇਜੋ", "Re-upload Screenshot")
    fun approve(lang: AppLanguage) = t(lang, "ਅਪਰੂਵ", "Approve")
    fun reject(lang: AppLanguage) = t(lang, "ਰਿਜੈਕਟ", "Reject")
    fun createItem(lang: AppLanguage) = t(lang, "ਨਵੀਂ ਲੋਕੇਸ਼ਨ ਪਾਓ", "Add Location Item")
    fun createUser(lang: AppLanguage) = t(lang, "ਨਵਾਂ ਯੂਜ਼ਰ ਬਣਾਓ", "Create User")
    fun saveSettings(lang: AppLanguage) = t(lang, "ਸੇਵ ਕਰੋ", "Save Settings")
    fun signOut(lang: AppLanguage) = t(lang, "ਸਾਈਨ ਆਊਟ", "Sign Out")
    fun cancel(lang: AppLanguage) = t(lang, "ਰੱਦ ਕਰੋ", "Cancel")
    fun delete(lang: AppLanguage) = t(lang, "ਮਿਟਾਓ", "Delete")
    fun edit(lang: AppLanguage) = t(lang, "ਬਦਲੋ", "Edit")

    // Media labels
    fun photo(lang: AppLanguage) = t(lang, "ਫੋਟੋ", "Photo")
    fun video(lang: AppLanguage) = t(lang, "ਵੀਡੀਓ", "Video")
    fun audio(lang: AppLanguage) = t(lang, "ਆਡੀਓ", "Audio")
    fun locationWhere(lang: AppLanguage) = t(lang, "ਇਹ ਚੀਜ਼/ਫੋਟੋ ਕਿੱਥੇ ਪਈ ਹੈ", "Item Location")
    fun botimNumber(lang: AppLanguage) = t(lang, "Botim ਨੰਬਰ", "Botim Number")
    fun eAndMoneyNumber(lang: AppLanguage) = t(lang, "e& money ਨੰਬਰ", "e& money Number")
    fun secretNote(lang: AppLanguage) = t(lang, "ਹੋਰ ਜਾਣਕਾਰੀ / ਪਤਾ", "Directions / Notes")
}
