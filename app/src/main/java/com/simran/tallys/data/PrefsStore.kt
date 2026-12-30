package com.simran.tallys.data

import android.content.Context
import com.simran.tallys.util.MoneyFormat

object PrefsStore {
    private const val PREFS_NAME = "tallys_prefs"

    const val DEMO_OTP = "123456"

    private const val KEY_CURRENCY = "currencyCode"
    private const val KEY_SIGNED_IN = "profile.isSignedIn"
    private const val KEY_COUNTRY_CODE = "profile.countryCode"
    private const val KEY_PHONE = "profile.phoneNumber"
    private const val KEY_NAME = "profile.fullName"
    private const val KEY_EMAIL = "profile.email"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getCurrency(context: Context): String =
        prefs(context).getString(KEY_CURRENCY, null) ?: MoneyFormat.defaultCurrencyCode()

    fun setCurrency(context: Context, code: String) {
        prefs(context).edit().putString(KEY_CURRENCY, code).apply()
    }

    fun isSignedIn(context: Context): Boolean = prefs(context).getBoolean(KEY_SIGNED_IN, false)
    fun getCountryCode(context: Context): String = prefs(context).getString(KEY_COUNTRY_CODE, "+91") ?: "+91"
    fun getPhone(context: Context): String = prefs(context).getString(KEY_PHONE, "") ?: ""
    fun getFullName(context: Context): String = prefs(context).getString(KEY_NAME, "") ?: ""
    fun getEmail(context: Context): String = prefs(context).getString(KEY_EMAIL, "") ?: ""

    fun saveProfile(
        context: Context,
        isSignedIn: Boolean,
        countryCode: String,
        phone: String,
        fullName: String,
        email: String
    ) {
        prefs(context).edit()
            .putBoolean(KEY_SIGNED_IN, isSignedIn)
            .putString(KEY_COUNTRY_CODE, countryCode)
            .putString(KEY_PHONE, phone)
            .putString(KEY_NAME, fullName)
            .putString(KEY_EMAIL, email)
            .apply()
    }

    fun clearProfile(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_SIGNED_IN, false)
            .putString(KEY_PHONE, "")
            .putString(KEY_NAME, "")
            .putString(KEY_EMAIL, "")
            .apply()
    }

    val countryCodes: List<Pair<String, String>> = listOf(
        "+91" to "India (+91)",
        "+1" to "US / Canada (+1)",
        "+44" to "United Kingdom (+44)",
        "+62" to "Indonesia (+62)",
        "+65" to "Singapore (+65)",
        "+66" to "Thailand (+66)",
        "+971" to "UAE (+971)",
        "+61" to "Australia (+61)",
        "+49" to "Germany (+49)",
        "+33" to "France (+33)",
        "+81" to "Japan (+81)",
    )
}
