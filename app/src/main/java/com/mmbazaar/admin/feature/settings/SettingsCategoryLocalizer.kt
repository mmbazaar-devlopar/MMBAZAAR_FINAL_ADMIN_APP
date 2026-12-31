package com.mmbazaar.admin.feature.settings

import android.content.Context

/**
 * Presentation-only localization adapter for the settings catalogue.
 *
 * Stable category IDs are translated into resource names; domain IDs, ownership,
 * availability, permissions and route contracts remain unchanged.
 */
internal object SettingsCategoryLocalizer {
    fun localize(context: Context, category: SettingsCategoryRegistry.Category): SettingsCategoryRegistry.Category {
        val resourcePrefix = "settings_category_${category.categoryId.replace('.', '_')}"
        return category.copy(
            title = localized(context, "${resourcePrefix}_title", category.title),
            description = localized(context, "${resourcePrefix}_description", category.description),
            statusReason = localized(context, "${resourcePrefix}_status_reason", category.statusReason),
            definitions = category.definitions.map { definition ->
                val definitionPrefix = "settings_definition_${definition.settingId.replace(".", "_")}"
                definition.copy(
                    displayName = localized(context, "${definitionPrefix}_name", definition.displayName),
                    description = localized(context, "${definitionPrefix}_description", definition.description),
                    validationSummary = localizedValidation(context, definition.validationSummary)
                )
            }
        )
    }

    private fun localizedValidation(context: Context, fallback: String): String {
        val resourceName = when {
            fallback.startsWith("Allowed values: bn, en") -> "settings_validation_language_values"
            fallback.startsWith("Allowed values: Asia/Dhaka, UTC") -> "settings_validation_timezone_values"
            fallback.startsWith("Allowed values: system, light, dark") -> "settings_validation_theme_values"
            fallback.startsWith("Required, 2–120 characters") -> "settings_validation_own_profile_display_name"
            fallback.startsWith("Optional, up to 160 characters") -> "settings_validation_own_profile_legal_name"
            fallback.startsWith("Optional, valid email address") -> "settings_validation_own_profile_support_email"
            fallback.startsWith("Optional, 7–24 characters") -> "settings_validation_own_profile_support_phone"
            fallback.startsWith("Optional, up to 500 characters") -> "settings_validation_own_profile_address"
            fallback.startsWith("Optional, valid HTTPS URL") -> "settings_validation_own_profile_website"
            fallback.startsWith("Category attribute templates are managed through Own PIM") -> "settings_validation_own_catalogue_attributes"
            fallback.startsWith("Media upload is quarantined until scanner policy") -> "settings_validation_own_catalogue_media"
            fallback.startsWith("Not editable until SKU generation") -> "settings_validation_own_catalogue_sku"
            fallback.startsWith("Not editable until bulk edit") -> "settings_validation_own_catalogue_bulk_edit"
            fallback.startsWith("Only the configured MM BAZAAR website") -> "settings_validation_official_channel_urls"
            else -> "settings_validation_unregistered"
        }
        return localized(context, resourceName, fallback)
    }

    private fun localized(context: Context, resourceName: String, fallback: String): String {
        val resourceId = context.resources.getIdentifier(resourceName, "string", context.packageName)
        return if (resourceId == 0) fallback else context.getString(resourceId)
    }
}
