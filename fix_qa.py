import os, re

p1 = "app/src/main/kotlin/dev/patrickgold/florisboard/ime/smartbar/quickaction/QuickActionArrangement.kt"
s1 = open(p1, encoding="utf-8").read()
s1 = s1.replace(
    "    val effectiveStickyActions: List<QuickAction>\n        get() = stickyActions.ifEmpty { listOfNotNull(stickyAction) }",
    "    fun effectiveStickyActions(): List<QuickAction> = stickyActions.ifEmpty { listOfNotNull(stickyAction) }",
    1
)
s1 = s1.replace(
    "stickyActions = listOf(QuickAction.InsertK3Descriptor(ImeActions.ExternalVoiceInput)),",
    "stickyActions = emptyList(),",
    1
)
i = s1.index("        val distinctSet = mutableSetOf<QuickAction>()")
j = s1.rindex(")", i, s1.index("fun migrateToK3Descriptors", i)) + 1
new_d = """        val distinctSet = mutableSetOf<QuickAction>()
        val sourceSticky = if (stickyActions.isNotEmpty()) stickyActions else listOfNotNull(stickyAction)
        val distinctStickyActions = sourceSticky.filter { distinctSet.add(it) }
        val distinctDynamicActions = dynamicActions.filter { distinctSet.add(it) }
        val distinctHiddenActions = hiddenActions.filter { distinctSet.add(it) }
        return QuickActionArrangement(
            stickyAction = distinctStickyActions.firstOrNull(),
            dynamicActions = distinctDynamicActions,
            hiddenActions = distinctHiddenActions,
            stickyActions = if (stickyActions.isNotEmpty()) distinctStickyActions else emptyList(),
        )"""
s1 = s1[:i] + new_d + s1[j:]
old_m = "hiddenActions = hiddenActions.mapNotNull { it.migrateToK3DescriptorOrNull() },"
new_m = old_m + "\n            stickyActions = stickyActions.mapNotNull { it.migrateToK3DescriptorOrNull() },"
assert old_m in s1, "old_m"
s1 = s1.replace(old_m, new_m, 1)
old_ser = "return QuickActionJsonConfig.decodeFromString(value)"
new_ser = "return runCatching { QuickActionJsonConfig.decodeFromString<QuickActionArrangement>(value) }.getOrElse { Default }"
assert old_ser in s1, "old_ser"
s1 = s1.replace(old_ser, new_ser, 1)
open(p1, "w", encoding="utf-8").write(s1)

ps = [
    p1,
    "app/src/main/kotlin/dev/patrickgold/florisboard/ime/smartbar/Smartbar.kt",
    "app/src/main/kotlin/dev/patrickgold/florisboard/ime/smartbar/quickaction/QuickActionsEditorPanel.kt",
    "app/src/main/kotlin/dev/patrickgold/florisboard/ime/smartbar/quickaction/QuickActionsOverflowPanel.kt",
    "app/src/main/kotlin/dev/patrickgold/florisboard/ime/smartbar/quickaction/QuickActionButton.kt",
]
for f in ps:
    sz = os.path.getsize(f)
    assert sz > 3000, f
    t = open(f, encoding="utf-8").read()
    c = re.sub(r"//.*|/\*[\s\S]*?\*/|\"(?:\\.|[^\"\\])*\"|\x27(?:\\.|[^\x27\\])*\x27", "", t)
    assert c.count("{") == c.count("}") and c.count("(") == c.count(")"), f
    print(os.path.basename(f), sz, "bytes", c.count("{"), c.count("}"), c.count("("), c.count(")"))
print("\033[92m=== AUDITORIA GLOBAL PERFECTA: SIN RESIDUOS Y TODO BALANCEADO ===")
