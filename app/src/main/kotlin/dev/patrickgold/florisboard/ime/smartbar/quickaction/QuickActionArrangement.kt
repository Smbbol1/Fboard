/*
 * Copyright (C) 2022-2025 The FlorisBoard Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://apache.org
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.patrickgold.florisboard.ime.smartbar.quickaction

import androidx.compose.runtime.mutableStateOf
import dev.patrickgold.florisboard.ime.keyboard.KeyData
import dev.patrickgold.florisboard.ime.keyboard3.ImeActions
import dev.patrickgold.florisboard.ime.text.keyboard.TextKeyData
import dev.patrickgold.jetpref.datastore.model.PreferenceSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.plus
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.serializer

val QuickActionJsonConfig = Json {
    classDiscriminator = "$"
    encodeDefaults = false
    ignoreUnknownKeys = true
    isLenient = false

    serializersModule += SerializersModule {
        polymorphic(QuickAction::class) {
            subclass(QuickAction.InsertKey::class, QuickAction.InsertKey.serializer())
            subclass(QuickAction.InsertText::class, QuickAction.InsertText.serializer())
            subclass(QuickAction.InsertK3Descriptor::class, QuickAction.InsertK3Descriptor.serializer())
            defaultDeserializer { QuickAction.InsertKey.serializer() }
        }
        polymorphic(KeyData::class) {
            subclass(TextKeyData::class, TextKeyData.serializer())
        }
    }
}

object QuickActionSwapState {
    val selectedAction = mutableStateOf<QuickAction?>(null)
}

data class QuickActionArrangement(
    val stickyAction: QuickAction? = null,
    val dynamicActions: List<QuickAction>,
    val hiddenActions: List<QuickAction>,
    val stickyActions: List<QuickAction> = emptyList(),
) {
    fun effectiveStickyActions(): List<QuickAction> = stickyActions.ifEmpty { listOfNotNull(stickyAction) }

    operator fun contains(action: QuickAction): Boolean {
        return effectiveStickyActions().contains(action) || dynamicActions.contains(action) || hiddenActions.contains(action)
    }

val QuickActionJsonConfig = Json {
    classDiscriminator = "$"
    encodeDefaults = false
    ignoreUnknownKeys = true
    isLenient = false

    serializersModule += SerializersModule {
        polymorphic(QuickAction::class) {
            subclass(QuickAction.InsertKey::class, QuickAction.InsertKey.serializer())
            subclass(QuickAction.InsertText::class, QuickAction.InsertText.serializer())
            subclass(QuickAction.InsertK3Descriptor::class, QuickAction.InsertK3Descriptor.serializer())
            defaultDeserializer { QuickAction.InsertKey.serializer() }
        }
        polymorphic(KeyData::class) {
            subclass(TextKeyData::class, TextKeyData.serializer())
        }
    }
}

object QuickActionSwapState {
    val selectedAction = mutableStateOf<QuickAction?>(null)
}

data class QuickActionArrangement(
    val stickyAction: QuickAction? = null,
    val dynamicActions: List<QuickAction>,
    val hiddenActions: List<QuickAction>,
    val stickyActions: List<QuickAction> = emptyList(),
) {
    fun effectiveStickyActions(): List<QuickAction> = stickyActions.ifEmpty { listOfNotNull(stickyAction) }

    operator fun contains(action: QuickAction): Boolean {
        return effectiveStickyActions().contains(action) || dynamicActions.contains(action) || hiddenActions.contains(action)
    }

    fun distinct(): QuickActionArrangement {
        val distinctSet = mutableSetOf<QuickAction>()
        val sourceSticky = if (stickyActions.isNotEmpty()) stickyActions else listOfNotNull(stickyAction)
        val distinctStickyActions = sourceSticky.filter { distinctSet.add(it) }
        val distinctDynamicActions = dynamicActions.filter { distinctSet.add(it) }
        val distinctHiddenActions = hiddenActions.filter { distinctSet.add(it) }
        return QuickActionArrangement(
            stickyAction = distinctStickyActions.firstOrNull(),
            dynamicActions = distinctDynamicActions,
            hiddenActions = distinctHiddenActions,
            stickyActions = if (stickyActions.isNotEmpty()) distinctStickyActions else emptyList(),
        )
    }

    fun migrateToK3Descriptors(): QuickActionArrangement {
        return QuickActionArrangement(
            stickyAction = stickyAction?.migrateToK3DescriptorOrNull(),
            dynamicActions = dynamicActions.mapNotNull { it.migrateToK3DescriptorOrNull() },
            hiddenActions = hiddenActions.mapNotNull { it.migrateToK3DescriptorOrNull() },
            stickyActions = stickyActions.mapNotNull { it.migrateToK3DescriptorOrNull() },
        )
    }

    companion object {
        val Default = QuickActionArrangement(
            stickyAction = QuickAction.InsertK3Descriptor(ImeActions.ExternalVoiceInput),
            dynamicActions = listOf(
                QuickAction.InsertK3Descriptor(ImeActions.OpenQuickActionsOverflow),
                QuickAction.InsertK3Descriptor(ImeActions.Undo),
                QuickAction.InsertK3Descriptor(ImeActions.Redo),
                QuickAction.InsertK3Descriptor(ImeActions.Copy),
                QuickAction.InsertK3Descriptor(ImeActions.Paste),
                QuickAction.InsertK3Descriptor(ImeActions.ClipboardManager),
                QuickAction.InsertK3Descriptor(ImeActions.Settings),
            ),

    fun distinct(): QuickActionArrangement {
        val distinctSet = mutableSetOf<QuickAction>()
        val sourceSticky = if (stickyActions.isNotEmpty()) stickyActions else listOfNotNull(stickyAction)
        val distinctStickyActions = sourceSticky.filter { distinctSet.add(it) }
        val distinctDynamicActions = dynamicActions.filter { distinctSet.add(it) }
        val distinctHiddenActions = hiddenActions.filter { distinctSet.add(it) }
        return QuickActionArrangement(
            stickyAction = distinctStickyActions.firstOrNull(),
            dynamicActions = distinctDynamicActions,
            hiddenActions = distinctHiddenActions,
            stickyActions = if (stickyActions.isNotEmpty()) distinctStickyActions else emptyList(),
        )
    }

    fun migrateToK3Descriptors(): QuickActionArrangement {
        return QuickActionArrangement(
            stickyAction = stickyAction?.migrateToK3DescriptorOrNull(),
            dynamicActions = dynamicActions.mapNotNull { it.migrateToK3DescriptorOrNull() },
            hiddenActions = hiddenActions.mapNotNull { it.migrateToK3DescriptorOrNull() },
            stickyActions = stickyActions.mapNotNull { it.migrateToK3DescriptorOrNull() },
        )
    }

    companion object {
        val Default = QuickActionArrangement(
            stickyAction = QuickAction.InsertK3Descriptor(ImeActions.ExternalVoiceInput),
            dynamicActions = listOf(
                QuickAction.InsertK3Descriptor(ImeActions.OpenQuickActionsOverflow),
                QuickAction.InsertK3Descriptor(ImeActions.Undo),
                QuickAction.InsertK3Descriptor(ImeActions.Redo),
                QuickAction.InsertK3Descriptor(ImeActions.Copy),
                QuickAction.InsertK3Descriptor(ImeActions.Paste),
                QuickAction.InsertK3Descriptor(ImeActions.ClipboardManager),
                QuickAction.InsertK3Descriptor(ImeActions.Settings),
            ),
            hiddenActions = listOf(
                QuickAction.InsertK3Descriptor(ImeActions.SelectAll),
                QuickAction.InsertK3Descriptor(ImeActions.Cut),
                QuickAction.InsertK3Descriptor(ImeActions.ToggleOneHandedMode),
                QuickAction.InsertK3Descriptor(ImeActions.ToggleIncognitoMode),
                QuickAction.InsertK3Descriptor(ImeActions.ToggleAutocorrect),
                QuickAction.InsertK3Descriptor(ImeActions.ToggleSplitMode),
                QuickAction.InsertK3Descriptor(ImeActions.ToggleFloatingMode),
                QuickAction.InsertK3Descriptor(ImeActions.ArrowUp),
                QuickAction.InsertK3Descriptor(ImeActions.ArrowDown),
                QuickAction.InsertK3Descriptor(ImeActions.ArrowLeft),
                QuickAction.InsertK3Descriptor(ImeActions.ArrowRight),
                QuickAction.InsertK3Descriptor(ImeActions.MoveToStartOfLine),
                QuickAction.InsertK3Descriptor(ImeActions.MoveToEndOfLine),
                QuickAction.InsertK3Descriptor(ImeActions.DeleteWord),
                QuickAction.InsertK3Descriptor(ImeActions.ForwardDelete),
            ),
            stickyActions = emptyList(),
        )

        object Serializer : PreferenceSerializer<QuickActionArrangement> {
            override fun serialize(value: QuickActionArrangement): String {
                val obj = buildJsonObject {
                    put("stickyAction", QuickActionJsonConfig.encodeToJsonElement(serializer<QuickAction?>(), value.stickyAction))
                    put("dynamicActions", QuickActionJsonConfig.encodeToJsonElement(serializer<List<QuickAction>>(), value.dynamicActions))
                    put("hiddenActions", QuickActionJsonConfig.encodeToJsonElement(serializer<List<QuickAction>>(), value.hiddenActions))
                    put("stickyActions", QuickActionJsonConfig.encodeToJsonElement(serializer<List<QuickAction>>(), value.stickyActions))
                }
                return QuickActionJsonConfig.encodeToString(JsonObject.serializer(), obj)
            }

            override fun deserialize(value: String): QuickActionArrangement = runCatching {
                val obj = QuickActionJsonConfig.parseToJsonElement(value) as JsonObject
                QuickActionArrangement(
                    stickyAction = obj["stickyAction"]?.let { QuickActionJsonConfig.decodeFromJsonElement(serializer<QuickAction?>(), it) },
                    dynamicActions = obj["dynamicActions"]?.let { QuickActionJsonConfig.decodeFromJsonElement(serializer<List<QuickAction>>(), it) } ?: emptyList(),
                    hiddenActions = obj["hiddenActions"]?.let { QuickActionJsonConfig.decodeFromJsonElement(serializer<List<QuickAction>>(), it) } ?: emptyList(),
                    stickyActions = obj["stickyActions"]?.let { QuickActionJsonConfig.decodeFromJsonElement(serializer<List<QuickAction>>(), it) } ?: emptyList(),
                )
            }.getOrElse { Default }
        }
    }
}
            hiddenActions = listOf(
                QuickAction.InsertK3Descriptor(ImeActions.SelectAll),
                QuickAction.InsertK3Descriptor(ImeActions.Cut),
                QuickAction.InsertK3Descriptor(ImeActions.ToggleOneHandedMode),
                QuickAction.InsertK3Descriptor(ImeActions.ToggleIncognitoMode),
                QuickAction.InsertK3Descriptor(ImeActions.ToggleAutocorrect),
                QuickAction.InsertK3Descriptor(ImeActions.ToggleSplitMode),
                QuickAction.InsertK3Descriptor(ImeActions.ToggleFloatingMode),
                QuickAction.InsertK3Descriptor(ImeActions.ArrowUp),
                QuickAction.InsertK3Descriptor(ImeActions.ArrowDown),
                QuickAction.InsertK3Descriptor(ImeActions.ArrowLeft),
                QuickAction.InsertK3Descriptor(ImeActions.ArrowRight),
                QuickAction.InsertK3Descriptor(ImeActions.MoveToStartOfLine),
                QuickAction.InsertK3Descriptor(ImeActions.MoveToEndOfLine),
                QuickAction.InsertK3Descriptor(ImeActions.DeleteWord),
                QuickAction.InsertK3Descriptor(ImeActions.ForwardDelete),
            ),
            stickyActions = emptyList(),
        )

        object Serializer : PreferenceSerializer<QuickActionArrangement> {
            override fun serialize(value: QuickActionArrangement): String {
                val obj = buildJsonObject {
                    put("stickyAction", QuickActionJsonConfig.encodeToJsonElement(serializer<QuickAction?>(), value.stickyAction))
                    put("dynamicActions", QuickActionJsonConfig.encodeToJsonElement(serializer<List<QuickAction>>(), value.dynamicActions))
                    put("hiddenActions", QuickActionJsonConfig.encodeToJsonElement(serializer<List<QuickAction>>(), value.hiddenActions))
                    put("stickyActions", QuickActionJsonConfig.encodeToJsonElement(serializer<List<QuickAction>>(), value.stickyActions))
                }
                return QuickActionJsonConfig.encodeToString(JsonObject.serializer(), obj)
            }

            override fun deserialize(value: String): QuickActionArrangement = runCatching {
                val obj = QuickActionJsonConfig.parseToJsonElement(value) as JsonObject
                QuickActionArrangement(
                    stickyAction = obj["stickyAction"]?.let { QuickActionJsonConfig.decodeFromJsonElement(serializer<QuickAction?>(), it) },
                    dynamicActions = obj["dynamicActions"]?.let { QuickActionJsonConfig.decodeFromJsonElement(serializer<List<QuickAction>>(), it) } ?: emptyList(),
                    hiddenActions = obj["hiddenActions"]?.let { QuickActionJsonConfig.decodeFromJsonElement(serializer<List<QuickAction>>(), it) } ?: emptyList(),
                    stickyActions = obj["stickyActions"]?.let { QuickActionJsonConfig.decodeFromJsonElement(serializer<List<QuickAction>>(), it) } ?: emptyList(),
                )
            }.getOrElse { Default }
        }
    }
}
