/*
 * Copyright (C) 2022-2025 The FlorisBoard Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.patrickgold.florisboard.ime.smartbar.quickaction

import dev.patrickgold.florisboard.ime.keyboard.KeyData
import dev.patrickgold.florisboard.ime.keyboard3.ImeActions
import dev.patrickgold.florisboard.ime.text.keyboard.TextKeyData
import dev.patrickgold.jetpref.datastore.model.PreferenceSerializer
import androidx.compose.runtime.mutableStateOf
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.plus
import kotlinx.serialization.modules.polymorphic
import kotlin.contracts.contract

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

    inline fun forEach(block: (QuickAction) -> Unit) {
        contract {
            callsInPlace(block)
        }
        stickyAction?.let { block(it) }
        dynamicActions.forEach { block(it) }
        hiddenActions.forEach { block(it) }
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
        )    }

    fun migrateToK3Descriptors(): QuickActionArrangement {
        return QuickActionArrangement(
            stickyAction = stickyAction?.migrateToK3DescriptorOrNull(),
            dynamicActions = dynamicActions.mapNotNull { it.migrateToK3DescriptorOrNull() },
            hiddenActions = hiddenActions.mapNotNull { it.migrateToK3DescriptorOrNull() },
            stickyActions = stickyActions.mapNotNull { it.migrateToK3DescriptorOrNull() },
            stickyActions = stickyActions.mapNotNull { it.migrateToK3DescriptorOrNull() },
        )
    }

    companion object {
        val Default = QuickActionArrangement(
            stickyAction = QuickAction.InsertK3Descriptor(ImeActions.ExternalVoiceInput),
        stickyActions = emptyList(),
            dynamicActions = listOf(
                QuickAction.InsertK3Descriptor(ImeActions.ToggleFloatingWindow),
                QuickAction.InsertK3Descriptor(ImeActions.ToggleResizeMode),
                QuickAction.InsertK3Descriptor(ImeActions.Undo),
                QuickAction.InsertK3Descriptor(ImeActions.Redo),
                QuickAction.InsertK3Descriptor(ImeActions.ShowClipboardPanel),
                QuickAction.InsertK3Descriptor(ImeActions.Settings),
                QuickAction.InsertK3Descriptor(ImeActions.ShowMediaPanel),
                QuickAction.InsertK3Descriptor(ImeActions.ToggleCompactLayout),
                QuickAction.InsertK3Descriptor(ImeActions.ToggleAutocorrect),
                QuickAction.InsertK3Descriptor(ImeActions.TogglePersonalizedLearning),
                QuickAction.InsertK3Descriptor(ImeActions.ArrowUp),
                QuickAction.InsertK3Descriptor(ImeActions.ArrowDown),
                QuickAction.InsertK3Descriptor(ImeActions.ArrowLeft),
                QuickAction.InsertK3Descriptor(ImeActions.ArrowRight),
                QuickAction.InsertK3Descriptor(ImeActions.ClipboardClearPrimaryClip),
                QuickAction.InsertK3Descriptor(ImeActions.ClipboardCopy),
                QuickAction.InsertK3Descriptor(ImeActions.ClipboardCut),
                QuickAction.InsertK3Descriptor(ImeActions.ClipboardPaste),
                QuickAction.InsertK3Descriptor(ImeActions.SelectAll),
                QuickAction.InsertK3Descriptor(ImeActions.Share),
                QuickAction.InsertK3Descriptor(ImeActions.SwitchToNextSubtype),
                QuickAction.InsertK3Descriptor(ImeActions.Delete),
                QuickAction.InsertK3Descriptor(ImeActions.HideImeWindow),
            ),
            hiddenActions = emptyList(),
        )
    }

    object Serializer : PreferenceSerializer<QuickActionArrangement> {
            override fun serialize(v: QuickActionArrangement): String {
                val o = kotlinx.serialization.json.buildJsonObject {
                    put("stickyAction", QuickActionJsonConfig.encodeToJsonElement(kotlinx.serialization.serializer<QuickAction?>(), v.stickyAction))
                    put("dynamicActions", QuickActionJsonConfig.encodeToJsonElement(kotlinx.serialization.serializer<List<QuickAction>>(), v.dynamicActions))
                    put("hiddenActions", QuickActionJsonConfig.encodeToJsonElement(kotlinx.serialization.serializer<List<QuickAction>>(), v.hiddenActions))
                    put("stickyActions", QuickActionJsonConfig.encodeToJsonElement(kotlinx.serialization.serializer<List<QuickAction>>(), v.stickyActions))
                }
                return QuickActionJsonConfig.encodeToString(kotlinx.serialization.json.JsonObject.serializer(), o)
            }
            override fun deserialize(v: String): QuickActionArrangement = runCatching {
                val o = QuickActionJsonConfig.parseToJsonElement(v) as kotlinx.serialization.json.JsonObject
                QuickActionArrangement(
                    o["stickyAction"]?.let { QuickActionJsonConfig.decodeFromJsonElement(kotlinx.serialization.serializer<QuickAction?>(), it) },
                    o["dynamicActions"]?.let { QuickActionJsonConfig.decodeFromJsonElement(kotlinx.serialization.serializer<List<QuickAction>>(), it) } ?: emptyList(),
                    o["hiddenActions"]?.let { QuickActionJsonConfig.decodeFromJsonElement(kotlinx.serialization.serializer<List<QuickAction>>(), it) } ?: emptyList(),
                    o["stickyActions"]?.let { QuickActionJsonConfig.decodeFromJsonElement(kotlinx.serialization.serializer<List<QuickAction>>(), it) } ?: emptyList(),
                )
            }.getOrElse { Default }
        }
}
