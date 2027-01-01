package com.github.libretube.ui.preferences

import android.os.Bundle
import androidx.preference.Preference
import androidx.preference.SwitchPreferenceCompat
import com.github.libretube.R
import com.github.libretube.helpers.PreferenceHelper
import com.github.libretube.ui.base.BasePreferenceFragment

class V1ertixPremiumSettings : BasePreferenceFragment() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.v1ertix_premium, rootKey)
        findPreference<Preference>("v1_ads")?.setOnPreferenceClickListener { pref ->
            findPreference<SwitchPreferenceCompat>("sb_enabled_key")?.isChecked = true
            listOf("sponsor_category", "selfpromo_category", "interaction_category").forEach {
                PreferenceHelper.putString(it, "automatic")
            }
            pref.summary = "Включено: вставки будут пропускаться автоматически"
            true
        }
        findPreference<Preference>("v1_all")?.setOnPreferenceClickListener {
            for (i in 0 until preferenceScreen.preferenceCount) {
                (preferenceScreen.getPreference(i) as? SwitchPreferenceCompat)?.isChecked = true
            }
            true
        }
    }
}
