package com.posely.app.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.modules.plus
import com.posely.feature.camera.navigation.CameraKey
import com.posely.feature.camera.navigation.PhotoPreviewKey
import com.posely.feature.camera.navigation.cameraNavSerializers
import com.posely.feature.camera.presentation.camera.CameraRoute
import com.posely.feature.camera.presentation.camera.model.CameraParams
import com.posely.feature.camera.presentation.preview.PreviewRoute
import com.posely.feature.camera.presentation.preview.PreviewParams
import com.posely.feature.home.navigation.HomeKey
import com.posely.feature.home.navigation.homeNavSerializers
import com.posely.feature.home.presentation.home.HomeRoute
import com.posely.feature.onboarding.navigation.IntroKey
import com.posely.feature.onboarding.navigation.LanguageKey
import com.posely.feature.onboarding.navigation.onboardingNavSerializers
import com.posely.feature.onboarding.presentation.intro.IntroRoute
import com.posely.feature.onboarding.presentation.language.LanguageRoute
import com.posely.feature.paywall.navigation.PaywallKey
import com.posely.feature.paywall.navigation.paywallNavSerializers
import com.posely.feature.paywall.presentation.paywall.PaywallRoute
import com.posely.feature.photos.navigation.MyPhotosKey
import com.posely.feature.photos.navigation.PhotoViewerKey
import com.posely.feature.photos.navigation.photosNavSerializers
import com.posely.feature.photos.presentation.gallery.GalleryRoute
import com.posely.feature.photos.presentation.viewer.ViewerRoute
import com.posely.feature.poses.navigation.PoseListKey
import com.posely.feature.poses.navigation.SAVED_CATEGORY
import com.posely.feature.poses.navigation.UnlockPoseKey
import com.posely.feature.poses.navigation.posesNavSerializers
import com.posely.feature.poses.presentation.list.PoseListRoute
import com.posely.feature.poses.presentation.unlock.UnlockRoute
import com.posely.feature.poses.presentation.unlock.model.UnlockParams
import com.posely.feature.settings.navigation.SettingsKey
import com.posely.feature.settings.navigation.settingsNavSerializers
import com.posely.feature.settings.presentation.settings.SettingsRoute
import com.posely.feature.templates.navigation.TemplateDetailKey
import com.posely.feature.templates.navigation.templatesNavSerializers
import com.posely.feature.templates.presentation.detail.TemplateDetailRoute
import com.posely.feature.templates.presentation.list.TemplatesRoute
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The composition root's navigation: owns the back stack, builds every entry,
 * resolves each entry's ViewModel and maps feature callbacks to keys.
 */
@Composable
fun PoselyNavHost(onboardingDone: Boolean) {
    val backStack = rememberNavBackStack(
        SavedStateConfiguration {
            serializersModule = onboardingNavSerializers +
                homeNavSerializers +
                posesNavSerializers +
                cameraNavSerializers +
                paywallNavSerializers +
                photosNavSerializers +
                settingsNavSerializers +
                templatesNavSerializers
        },
        if (onboardingDone) HomeKey else LanguageKey(),
    )

    NavDisplay(
        backStack = backStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        sceneStrategies = listOf(DialogSceneStrategy(), SinglePaneSceneStrategy()),
        onBack = { backStack.pop() },
        entryProvider = entryProvider {
            entry<LanguageKey> { key ->
                LanguageRoute(
                    viewModel = koinViewModel(parameters = { parametersOf(key.fromSettings) }),
                    onOpenIntro = { backStack.push(IntroKey) },
                    onClose = { backStack.pop() },
                )
            }
            entry<IntroKey> {
                IntroRoute(
                    viewModel = koinViewModel(),
                    onFinish = { backStack.resetTo(HomeKey) },
                )
            }
            entry<HomeKey> {
                var tab by rememberSaveable { mutableStateOf(MainTab.Poses) }
                BackHandler(enabled = tab != MainTab.Poses) { tab = MainTab.Poses }
                MainShell(selected = tab, onSelect = { tab = it }) {
                    when (tab) {
                        MainTab.Poses -> HomeRoute(
                            viewModel = koinViewModel(),
                            onOpenCamera = { poseId, variant -> backStack.push(CameraKey(poseId, variant)) },
                            onShowUnlock = { poseId, variant -> backStack.push(UnlockPoseKey(poseId, variant)) },
                            onOpenCategory = { categoryId -> backStack.push(PoseListKey(categoryId)) },
                            onOpenTemplates = { tab = MainTab.Templates },
                            onOpenSaved = { backStack.push(PoseListKey(SAVED_CATEGORY)) },
                            onOpenPaywall = { backStack.push(PaywallKey) },
                            onOpenSettings = { backStack.push(SettingsKey) },
                            onOpenMyPhotos = { tab = MainTab.MyPhotos },
                        )
                        MainTab.Templates -> TemplatesRoute(
                            viewModel = koinViewModel(),
                            onOpenTemplate = { templateId -> backStack.push(TemplateDetailKey(templateId)) },
                        )
                        MainTab.MyPhotos -> GalleryRoute(
                            viewModel = koinViewModel(),
                            onOpenPhoto = { uri -> backStack.push(PhotoViewerKey(uri)) },
                            onClose = { tab = MainTab.Poses },
                        )
                    }
                }
            }
            entry<TemplateDetailKey> { key ->
                TemplateDetailRoute(
                    viewModel = koinViewModel(parameters = { parametersOf(key.templateId) }),
                    onClose = { backStack.pop() },
                )
            }
            entry<PoseListKey> { key ->
                PoseListRoute(
                    viewModel = koinViewModel(parameters = { parametersOf(key.categoryId) }),
                    onOpenCamera = { poseId, variant -> backStack.push(CameraKey(poseId, variant)) },
                    onShowUnlock = { poseId, variant -> backStack.push(UnlockPoseKey(poseId, variant)) },
                    onClose = { backStack.pop() },
                )
            }
            entry<UnlockPoseKey>(metadata = DialogSceneStrategy.dialog()) { key ->
                UnlockRoute(
                    viewModel = koinViewModel(parameters = { parametersOf(UnlockParams(key.poseId, key.variantKey)) }),
                    // The dialog stays underneath: back from the paywall returns to it.
                    onOpenPaywall = { backStack.push(PaywallKey) },
                    onUnlocked = { poseId, variant ->
                        backStack.pop()
                        backStack.push(CameraKey(poseId, variant))
                    },
                    onClose = { backStack.pop() },
                )
            }
            entry<CameraKey> { key ->
                CameraRoute(
                    viewModel = koinViewModel(parameters = { parametersOf(CameraParams(key.poseId, key.variantKey)) }),
                    onOpenPreview = { path -> backStack.push(PhotoPreviewKey(path, key.poseId)) },
                    onClose = { backStack.pop() },
                )
            }
            entry<PhotoPreviewKey> { key ->
                PreviewRoute(
                    viewModel = koinViewModel(parameters = { parametersOf(PreviewParams(key.path, key.poseId)) }),
                    onClose = { backStack.pop() },
                )
            }
            entry<MyPhotosKey> {
                GalleryRoute(
                    viewModel = koinViewModel(),
                    onOpenPhoto = { uri -> backStack.push(PhotoViewerKey(uri)) },
                    onClose = { backStack.pop() },
                )
            }
            entry<PhotoViewerKey> { key ->
                ViewerRoute(
                    viewModel = koinViewModel(parameters = { parametersOf(key.uri) }),
                    onClose = { backStack.pop() },
                )
            }
            entry<SettingsKey> {
                SettingsRoute(
                    viewModel = koinViewModel(),
                    onOpenLanguage = { backStack.push(LanguageKey(fromSettings = true)) },
                    onOpenMyPhotos = { backStack.push(MyPhotosKey) },
                    onClose = { backStack.pop() },
                )
            }
            entry<PaywallKey> {
                PaywallRoute(
                    viewModel = koinViewModel(),
                    onClose = { backStack.pop() },
                )
            }
        },
    )
}

/** Ignores a second push of the same key, so a double tap never stacks two screens. */
private fun MutableList<NavKey>.push(key: NavKey) {
    if (lastOrNull() != key) add(key)
}

private fun MutableList<NavKey>.pop() {
    if (size > 1) removeAt(lastIndex)
}

private fun MutableList<NavKey>.resetTo(key: NavKey) {
    add(key)
    while (size > 1) removeAt(0)
}
