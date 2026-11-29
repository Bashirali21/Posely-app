package com.posely.feature.templates.presentation.list

import com.posely.core.mvi.UiAction
import com.posely.core.mvi.UiEffect
import com.posely.core.mvi.UiState
import com.posely.data.templates.domain.model.Template
import com.posely.data.templates.domain.model.TemplateCategory

data class TemplatesUiState(
    val categories: List<TemplateCategory> = emptyList(),
    /** For you: every template in one random order, the user's own gender first. No category headings. */
    val forYou: List<Template> = emptyList(),
    /** null = the For you view. */
    val selectedCategoryId: String? = null,
    /** False until a Runware key is published: the tab shows a "coming soon" note. */
    val aiReady: Boolean = false,
) : UiState {
    /** What the grid shows: For you, or every template of the chosen category. */
    val visibleTemplates: List<Template>
        get() = selectedCategoryId?.let { id -> categories.firstOrNull { it.id == id }?.templates } ?: forYou
}

sealed interface TemplatesUiAction : UiAction {
    data class OnCategoryClick(val categoryId: String?) : TemplatesUiAction
    data class OnTemplateClick(val templateId: String) : TemplatesUiAction
}

sealed interface TemplatesUiEffect : UiEffect {
    data class OpenTemplate(val templateId: String) : TemplatesUiEffect
}
