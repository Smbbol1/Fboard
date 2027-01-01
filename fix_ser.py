p = "app/src/main/kotlin/dev/patrickgold/florisboard/ime/smartbar/quickaction/QuickActionArrangement.kt"
s = open(p, encoding="utf-8").read()
s = s.replace("@Serializable\n", "")
i = s.index("    object Serializer : PreferenceSerializer<QuickActionArrangement> {")
rep = """    object Serializer : PreferenceSerializer<QuickActionArrangement> {
        override fun serialize(value: QuickActionArrangement): String {
            val obj = kotlinx.serialization.json.buildJsonObject {
                put("stickyAction", QuickActionJsonConfig.encodeToJsonElement(kotlinx.serialization.serializer<QuickAction?>(), value.stickyAction))
                put("dynamicActions", QuickActionJsonConfig.encodeToJsonElement(kotlinx.serialization.serializer<List<QuickAction>>(), value.dynamicActions))
                put("hiddenActions", QuickActionJsonConfig.encodeToJsonElement(kotlinx.serialization.serializer<List<QuickAction>>(), value.hiddenActions))
                put("stickyActions", QuickActionJsonConfig.encodeToJsonElement(kotlinx.serialization.serializer<List<QuickAction>>(), value.stickyActions))
            }
            return QuickActionJsonConfig.encodeToString(kotlinx.serialization.json.JsonObject.serializer(), obj)
        }

        override fun deserialize(value: String): QuickActionArrangement = runCatching {
            val obj = QuickActionJsonConfig.parseToJsonElement(value) as kotlinx.serialization.json.JsonObject
            QuickActionArrangement(
                stickyAction = obj["stickyAction"]?.let { QuickActionJsonConfig.decodeFromJsonElement(kotlinx.serialization.serializer<QuickAction?>(), it) },
                dynamicActions = obj["dynamicActions"]?.let { QuickActionJsonConfig.decodeFromJsonElement(kotlinx.serialization.serializer<List<QuickAction>>(), it) } ?: emptyList(),
                hiddenActions = obj["hiddenActions"]?.let { QuickActionJsonConfig.decodeFromJsonElement(kotlinx.serialization.serializer<List<QuickAction>>(), it) } ?: emptyList(),
                stickyActions = obj["stickyActions"]?.let { QuickActionJsonConfig.decodeFromJsonElement(kotlinx.serialization.serializer<List<QuickAction>>(), it) } ?: emptyList(),
            )
        }.getOrElse { Default }
    }
}
}
"""
s = s[:i] + rep
assert s.count("{") == s.count("}") and s.count("(") == s.count(")")
open(p, "w", encoding="utf-8").write(s)
print("\033[92m=== OK SERIALIZER EXPLICITO Y LLAVES BALANCEADAS ===")
