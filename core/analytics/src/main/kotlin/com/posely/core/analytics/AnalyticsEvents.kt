package com.posely.core.analytics

/**
 * Every event the app sends, in one place. A name is "<where>_<what>_<how>",
 * e.g. new_user_done_click. Choice-based events build the name from the choice
 * (language_ur_click, home_category_cafe_click) so each choice is its own event.
 * Firebase rules: start with a letter, letters/digits/underscores, max 40 chars,
 * and never the reserved firebase_/google_/ga_ prefixes.
 */
object AnalyticsEvents {
    // Onboarding
    fun languageClick(languageTag: String) = safe("language_${languageTag}_click")
    const val LANGUAGE_CONTINUE_CLICK = "language_continue_click"
    fun onboardingGenderClick(gender: String) = safe("onboarding_${gender}_click")
    const val NEW_USER_DONE_CLICK = "new_user_done_click"

    // Home
    const val HOME_VIEW = "home_view"
    fun homeCategoryClick(categoryId: String) = safe("home_category_${categoryId}_click")
    fun homeFilterClick(filter: String) = safe("home_filter_${filter}_click")
    const val HOME_POSE_CLICK = "home_pose_click"
    const val HOME_SETTINGS_CLICK = "home_settings_click"
    const val HOME_MY_PHOTOS_CLICK = "home_my_photos_click"
    const val HOME_SAVED_CLICK = "home_saved_click"
    const val HOME_PRO_CLICK = "home_pro_click"

    // Pose list, unlock, paywall
    const val POSE_LIST_VIEW = "pose_list_view"
    const val POSE_LIST_POSE_CLICK = "pose_list_pose_click"
    const val POSE_LIST_SAVE_CLICK = "pose_list_save_click"
    const val UNLOCK_VIEW = "unlock_view"
    const val UNLOCK_WATCH_AD_CLICK = "unlock_watch_ad_click"
    const val UNLOCK_GO_PRO_CLICK = "unlock_go_pro_click"
    const val PAYWALL_VIEW = "paywall_view"
    const val PAYWALL_SUBSCRIBE_CLICK = "paywall_subscribe_click"
    const val PAYWALL_RESTORE_CLICK = "paywall_restore_click"
    const val PAYWALL_CLOSE_CLICK = "paywall_close_click"

    // Camera and preview
    const val CAMERA_VIEW = "camera_view"
    const val CAMERA_SHUTTER_CLICK = "camera_shutter_click"
    const val PREVIEW_SAVE_CLICK = "preview_save_click"
    const val PREVIEW_RETAKE_CLICK = "preview_retake_click"
    const val PHOTO_SAVED = "photo_saved"
    const val REVIEW_PROMPT_REQUESTED = "review_prompt_requested"

    // My photos
    const val MY_PHOTOS_VIEW = "my_photos_view"
    const val MY_PHOTOS_PHOTO_CLICK = "my_photos_photo_click"
    const val PHOTO_SHARE_CLICK = "photo_share_click"
    const val PHOTO_DELETE_CLICK = "photo_delete_click"
    const val PHOTO_DELETE_CONFIRM_CLICK = "photo_delete_confirm_click"

    // Settings
    const val SETTINGS_VIEW = "settings_view"
    const val SETTINGS_LANGUAGE_CLICK = "settings_language_click"
    fun settingsGenderClick(gender: String) = safe("settings_${gender}_click")
    const val SETTINGS_MY_PHOTOS_CLICK = "settings_my_photos_click"
    const val SETTINGS_RATE_CLICK = "settings_rate_click"
    fun rateStarClick(stars: Int) = "rate_${stars}_star_click"
    const val RATE_SUBMIT_CLICK = "rate_submit_click"
    const val RATE_NOT_NOW_CLICK = "rate_not_now_click"
    const val SETTINGS_SHARE_CLICK = "settings_share_click"
    const val SETTINGS_PRIVACY_CLICK = "settings_privacy_click"
    const val SETTINGS_CONTACT_CLICK = "settings_contact_click"

    // Usage per template and category: which poses people open, which categories end in a saved photo.
    fun poseClick(poseId: String) = safe("pose_${poseId}_click")
    fun categorySaved(categoryId: String) = safe("category_${categoryId}_saved")

    // Remote templates
    const val TEMPLATES_REMOTE_LOADED = "templates_remote_loaded"

    // AI templates
    const val TEMPLATES_VIEW = "templates_view"
    fun templatesCategoryClick(categoryId: String) = safe("templates_cat_${categoryId}_click")
    const val TEMPLATES_TEMPLATE_CLICK = "templates_template_click"
    const val TEMPLATE_PROMO_CLICK = "template_promo_click"
    const val TEMPLATE_PROMO_DISMISS = "template_promo_dismiss"
    const val TEMPLATE_DETAIL_VIEW = "template_detail_view"
    const val TEMPLATE_PHOTO_PICKED = "template_photo_picked"
    const val TEMPLATE_CONSENT_ACCEPT = "template_consent_accept"
    const val TEMPLATE_CREATE_CLICK = "template_create_click"
    const val TEMPLATE_GENERATED = "template_generated"
    const val TEMPLATE_BLOCKED = "template_blocked"
    const val TEMPLATE_FAILED = "template_failed"
    const val TEMPLATE_SAVE_CLICK = "template_save_click"
    const val TEMPLATE_SHARE_CLICK = "template_share_click"
    const val TEMPLATE_REPORT_CLICK = "template_report_click"
    const val TEMPLATE_REPORT_SENT = "template_report_sent"
    fun templateReportReason(reason: String) = safe("template_report_${reason}")

    // Bottom tabs
    const val TAB_POSES_CLICK = "tab_poses_click"
    const val TAB_TEMPLATES_CLICK = "tab_templates_click"
    const val TAB_MY_PHOTOS_CLICK = "tab_my_photos_click"

    /** Lowercase, only [a-z0-9_], cut to Firebase's 40-character limit. */
    private fun safe(name: String): String =
        name.lowercase().replace(Regex("[^a-z0-9_]"), "_").take(40)
}
