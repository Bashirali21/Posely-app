package com.posely.feature.templates.presentation.list

import androidx.lifecycle.viewModelScope
import com.posely.core.analytics.Analytics
import com.posely.core.analytics.AnalyticsEvents
import com.posely.core.mvi.BaseViewModel
import com.posely.data.settings.domain.model.GenderPreference
import com.posely.data.settings.domain.repository.SettingsRepository
import com.posely.data.templates.domain.repository.TemplateRepository
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import kotlin.random.Random

@KoinViewModel
class TemplatesViewModel(
    templates: TemplateRepository,
    settings: SettingsRepository,
    private val analytics: Analytics,
) : BaseViewModel<TemplatesUiAction, TemplatesUiState, TemplatesUiEffect>(TemplatesUiState()) {

    /** One shuffle per visit, so the grid doesn't jump around while it is on screen. */
    private val shuffleSeed = Random.nextLong()

    init {
        analytics.log(AnalyticsEvents.TEMPLATES_VIEW)
        viewModelScope.launch {
            combine(templates.catalog, templates.aiConfig, settings.getSettingsStream()) { catalog, ai, prefs ->
                Triple(catalog, ai, prefs.genderPreference)
            }.collect { (catalog, ai, preference) ->
                val preferred = when (preference) {
                    GenderPreference.Women -> "w"
                    GenderPreference.Men -> "m"
                    GenderPreference.Everyone -> null
                }
                // All templates, random, with the user's own gender first.
                val all = catalog.categories.flatMap { it.templates }.shuffled(Random(shuffleSeed))
                val forYou = if (preferred == null) all else all.filter { it.gender == preferred } + all.filter { it.gender != preferred }
                updateState { copy(categories = catalog.categories, forYou = forYou, aiReady = ai.isReady) }
            }
        }
    }

    override fun onAction(action: TemplatesUiAction) {
        when (action) {
            is TemplatesUiAction.OnCategoryClick -> {
                action.categoryId?.let { analytics.log(AnalyticsEvents.templatesCategoryClick(it)) }
                updateState { copy(selectedCategoryId = action.categoryId) }
            }
            is TemplatesUiAction.OnTemplateClick -> {
                analytics.log(AnalyticsEvents.TEMPLATES_TEMPLATE_CLICK)
                sendEffect(TemplatesUiEffect.OpenTemplate(action.templateId))
            }
        }
    }
}
