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
                    validationSummary = localized(
                        context,
                        "${definitionPrefix}_validation",
                        definition.validationSummary
                    )
                )
            }
        )
    }

    private fun localized(context: Context, resourceName: String, fallback: String): String {
        val resourceId = context.resources.getIdentifier(resourceName, "string", context.packageName)
        return if (resourceId == 0) fallback else context.getString(resourceId)
    }
}
