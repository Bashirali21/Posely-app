package com.posely.feature.templates.presentation.list

import androidx.lifecycle.viewModelScope
import com.posely.core.analytics.Analytics
import com.posely.core.analytics.AnalyticsEvents
import com.posely.core.mvi.BaseViewModel
import com.posely.data.templates.domain.model.forYouFeed
import com.posely.data.templates.domain.repository.TemplateRepository
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel
import kotlin.random.Random

@KoinViewModel
class TemplatesViewModel(
    templates: TemplateRepository,
    private val analytics: Analytics,
) : BaseViewModel<TemplatesUiAction, TemplatesUiState, TemplatesUiEffect>(TemplatesUiState()) {

    /** One shuffle per visit, so the grid doesn't jump around while it is on screen. */
    private val shuffleSeed = Random.nextLong()

    init {
        analytics.log(AnalyticsEvents.TEMPLATES_VIEW)
        viewModelScope.launch {
            combine(templates.catalog, templates.aiConfig) { catalog, ai -> catalog to ai }.collect { (catalog, ai) ->
                // For you = the ranked list (spread, same for everyone, no gender logic), then every other template
                // in random order. One shuffle per visit, so the grid does not jump around while it is on screen.
                val forYou = catalog.forYouFeed(shuffleSeed)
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
