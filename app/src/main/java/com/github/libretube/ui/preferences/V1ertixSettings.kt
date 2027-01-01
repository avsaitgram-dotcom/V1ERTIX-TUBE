package com.github.libretube.ui.preferences

import android.graphics.Color
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.preference.Preference
import com.github.libretube.BuildConfig
import com.github.libretube.R
import com.github.libretube.api.MediaServiceRepository
import com.github.libretube.api.SubscriptionHelper
import com.github.libretube.obj.ChannelIdentifier
import com.github.libretube.helpers.PreferenceHelper
import com.github.libretube.ui.base.BasePreferenceFragment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat

class V1ertixSettings : BasePreferenceFragment() {
    private var job: Job? = null

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.v1ertix_settings, rootKey)

        listOf("v1_name", "v1_channel", "v1_badge", "v1_subs", "v1_likes", "v1_views",
            "v1_fake", "v1_fake_subs", "v1_fake_likes", "v1_fake_views").forEach { key ->
            findPreference<Preference>(key)?.setOnPreferenceChangeListener { _, _ ->
                // redraw after the new value has been saved
                view?.post { updateCard() }
                true
            }
        }
        findPreference<Preference>("v1_card")?.setOnPreferenceClickListener {
            updateCard()
            true
        }
        findPreference<Preference>("v1_premium")?.setOnPreferenceClickListener {
            findNavController().navigate(R.id.action_global_v1ertixPremium)
            true
        }
        findPreference<Preference>("v1_look")?.setOnPreferenceClickListener {
            findNavController().navigate(R.id.action_global_appearanceSettings)
            true
        }
        findPreference<Preference>("v1_about")?.summary =
            "V1ERTIX TUBE v${BuildConfig.VERSION_NAME}, на основе LibreTube (GPL-3.0)"
        updateCard()
    }

    private fun updateCard() {
        val card = findPreference<Preference>("v1_card") ?: return
        val name = PreferenceHelper.getString("v1_name", "").ifBlank { "Мой профиль" }
        val title = SpannableStringBuilder(name)
        if (PreferenceHelper.getBoolean("v1_badge", true)) {
            title.append(" ")
            val start = title.length
            title.append("✔")
            title.setSpan(
                ForegroundColorSpan(Color.parseColor("#2196F3")),
                start, title.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        card.title = title
        card.summary = "Загрузка…"

        val channelId = PreferenceHelper.getString("v1_channel", "").trim()
        job?.cancel()
        job = lifecycleScope.launch {
            val mySubscriptions = withContext(Dispatchers.IO) {
                runCatching { SubscriptionHelper.getSubscriptions().size }.getOrNull()
            }
            val channel = if (channelId.isEmpty()) null else withContext(Dispatchers.IO) {
                runCatching {
                    MediaServiceRepository.instance.getChannel(ChannelIdentifier.Id(channelId))
                }.getOrNull()
            }
            val format = NumberFormat.getIntegerInstance()
            val lines = mutableListOf<String>()
            if (PreferenceHelper.getBoolean("v1_subs", true)) {
                val count = channel?.subscriberCount?.takeIf { it >= 0 }
                lines += "Подписчики: " + (count?.let(format::format) ?: "нет данных")
            }
            if (PreferenceHelper.getBoolean("v1_likes", true)) {
                lines += "Лайки: нет данных (общий счётчик канала недоступен)"
            }
            if (PreferenceHelper.getBoolean("v1_views", true)) {
                val videos = channel?.tabs?.firstOrNull { it.name == "videos" }?.let { tab ->
                    withContext(Dispatchers.IO) {
                        runCatching {
                            MediaServiceRepository.instance.getChannelTab(tab.data).content
                                .map { it.toStreamItem() }
                        }.getOrNull()
                    }
                }
                val views = videos?.mapNotNull { it.views?.takeIf { v -> v >= 0 } }
                lines += if (views.isNullOrEmpty()) "Просмотры: нет данных"
                else "Просмотры (${views.size} загруженных видео): ${format.format(views.sum())}"
            }
            lines += "Мои подписки: " + (mySubscriptions?.toString() ?: "нет данных")
            if (channelId.isNotEmpty() && channel == null) lines += "Канал не загрузился: проверьте ID и сеть"
            if (PreferenceHelper.getBoolean("v1_fake", false)) {
                listOf(
                    Triple("v1_subs", "v1_fake_subs", "Подписчики"),
                    Triple("v1_likes", "v1_fake_likes", "Лайки"),
                    Triple("v1_views", "v1_fake_views", "Просмотры")
                ).forEach { (show, key, label) ->
                    val number = PreferenceHelper.getString(key, "").filter { it.isDigit() }.toLongOrNull()
                    val index = lines.indexOfFirst { it.startsWith(label) }
                    if (PreferenceHelper.getBoolean(show, true) && number != null && index >= 0) {
                        lines[index] = "$label: ${format.format(number)} (визуально)"
                    }
                }
            }
            card.summary = lines.joinToString("\n")
        }
    }
}
