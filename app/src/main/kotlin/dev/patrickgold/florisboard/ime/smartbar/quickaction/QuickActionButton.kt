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

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import dev.patrickgold.florisboard.app.FlorisPreferenceStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import dev.patrickgold.florisboard.ime.voice.VoskOfflineEngine
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.patrickgold.compose.tooltip.PlainTooltip
import dev.patrickgold.florisboard.ime.keyboard3.ImeActions
import dev.patrickgold.florisboard.ime.keyboard3.LocalImeController
import dev.patrickgold.florisboard.ime.keyboard3.ui.Display3
import dev.patrickgold.florisboard.ime.keyboard3.ui.ImeKeyButton
import dev.patrickgold.florisboard.ime.keyboard3.ui.rememberDerivedEnabledState
import dev.patrickgold.florisboard.ime.theme.FlorisImeUi
import org.florisboard.lib.snygg.ui.SnyggText

enum class QuickActionBarType {
    INTERACTIVE_BUTTON,
    INTERACTIVE_TILE,
    EDITOR_TILE;
}

@Composable
fun QuickActionButton(
    action: QuickAction,
    modifier: Modifier = Modifier,
    type: QuickActionBarType = QuickActionBarType.INTERACTIVE_BUTTON,
) {
    val imeController = LocalImeController.current
    val imeState by imeController.activeState.collectAsState()
    val descriptor  = remember(action) {
        if (action is QuickAction.InsertK3Descriptor) {
            action.descriptor
        } else {
            ImeActions.NoopSpacer
        }
    }
    val derivedEnabledState by rememberDerivedEnabledState(descriptor)
    val isEnabled = type != QuickActionBarType.EDITOR_TILE && derivedEnabledState
    val elementName = when (type) {
        QuickActionBarType.INTERACTIVE_BUTTON -> FlorisImeUi.SmartbarActionKey
        QuickActionBarType.INTERACTIVE_TILE -> FlorisImeUi.SmartbarActionTile
        QuickActionBarType.EDITOR_TILE -> FlorisImeUi.SmartbarActionsEditorTile
    }.elementName

    val isVoiceListening = descriptor == ImeActions.ExternalVoiceInput && VoskOfflineEngine.isListening
    val blinkAlpha = if (isVoiceListening) rememberInfiniteTransition(label = "mic").animateFloat(1f, 0.25f, infiniteRepeatable(tween(450), RepeatMode.Reverse), label = "a").value else 1f
    val micMod = if (isVoiceListening) modifier.aspectRatio(1f).alpha(blinkAlpha).background(Color(0xFFDC2626), CircleShape) else modifier.aspectRatio(1f)
    val prefs by FlorisPreferenceStore
    val scope = rememberCoroutineScope()
    val swapTarget = QuickActionSwapState.selectedAction.value
    val isSwapSelected = type == QuickActionBarType.INTERACTIVE_BUTTON && swapTarget == action
    val swapMod = if (isSwapSelected) micMod.border(2.dp, Color(0xFFFACC15), RoundedCornerShape(10.dp)).background(Color(0x40FACC15), RoundedCornerShape(10.dp)) else micMod
    val gestureMod = swapMod.pointerInput(action, type, swapTarget) {
        if (descriptor == ImeActions.ToggleActionsOverflow) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (type == QuickActionBarType.INTERACTIVE_BUTTON) {
                var triggered = false
                val job = scope.launch {
                    delay(450)
                    triggered = true
                    if (QuickActionSwapState.selectedAction.value == action) {
                        QuickActionSwapState.selectedAction.value = null
                    } else {
                        QuickActionSwapState.selectedAction.value = action
                        if (!imeState.isActionsOverflowVisible) {
                            imeController.updateStateBlocking { emitDescriptor(ImeActions.ToggleActionsOverflow) }
                        }
                    }
                }
                waitForUpOrCancellation(pass = PointerEventPass.Initial)
                job.cancel()
                if (triggered) down.consume()
            } else if (type == QuickActionBarType.INTERACTIVE_TILE && swapTarget != null) {
                val up = waitForUpOrCancellation(pass = PointerEventPass.Initial)
                if (up != null) {
                    up.consume()
                    scope.launch {
                        val cur = prefs.smartbar.actionArrangement.get()
                        val newSticky = cur.stickyAction?.let { if (it == swapTarget) action else it }
                        val newStickies = cur.stickyActions.map { if (it == swapTarget) action else it }
                        val newDyn = cur.dynamicActions.map { if (it == swapTarget) action else it }
                        val newHid = cur.hiddenActions.map { if (it == swapTarget) action else it }
                        prefs.smartbar.actionArrangement.set(cur.copy(stickyAction = newSticky, stickyActions = newStickies, dynamicActions = newDyn, hiddenActions = newHid).distinct())
                        QuickActionSwapState.selectedAction.value = null
                        imeController.updateStateBlocking { state = state.copy(flags = state.flags.withActionsOverflowVisible(false)) }
                    }
                }
            }
        }
    }
    PlainTooltip(action.computeTooltip(imeState), enabled = type == QuickActionBarType.INTERACTIVE_BUTTON) {
        ImeKeyButton(
            elementName = elementName,
            output = descriptor,
            isEnabled = isEnabled,
            modifier = gestureMod,
        ) { display ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Render foreground
                Display3(
                    display = display,
                    elementName = "$elementName-icon",
                )
                // Render additional info if this is a tile
                if (type != QuickActionBarType.INTERACTIVE_BUTTON) {
                    SnyggText(
                        elementName = "$elementName-text",
                        text = action.computeDisplayName(imeState),
                    )
                }
            }
        }
    }
}
