package no.nodkontakter.notificationalarms

import org.json.JSONArray
import org.json.JSONObject

object NotificationAlarmCodec {
    fun encode(state: NotificationAlarmState): String = JSONObject().put("schema", 1).put("enabled", state.enabled)
        .put("rules", JSONArray().apply { state.rules.forEach { rule -> put(JSONObject()
            .put("id", rule.id).put("package", rule.packageName).put("label", rule.appLabel)
            .put("code", rule.code).put("text", rule.alarmText).put("enabled", rule.enabled)) } })
        .put("receipts", JSONArray(state.receipts))
        .put("active", JSONArray().apply { state.active.forEach { alarm -> put(JSONObject()
            .put("id", alarm.ruleId).put("label", alarm.appLabel).put("text", alarm.alarmText)
            .put("time", alarm.triggeredAt).put("test", alarm.test)) } })
        .put("session", state.session ?: "").toString()
    fun decode(value: String): NotificationAlarmState {
        require(value.length <= 1_000_000)
        val root = JSONObject(value); require(root.getInt("schema") == 1)
        val rules = root.getJSONArray("rules"); require(rules.length() <= MAX_ALARM_RULES)
        val active = root.getJSONArray("active"); require(active.length() <= MAX_ALARM_RULES)
        val receipts = root.getJSONArray("receipts"); require(receipts.length() <= MAX_ALARM_RECEIPTS)
        return NotificationAlarmState(root.getBoolean("enabled"), List(rules.length()) { index ->
            val r = rules.getJSONObject(index)
            NotificationAlarmRule(r.getString("id"), r.getString("package"), r.getString("label"), r.getString("code"), r.getString("text"), r.getBoolean("enabled"))
        }, List(receipts.length()) { receipts.getString(it) }, List(active.length()) { index ->
            val a = active.getJSONObject(index)
            ActiveNotificationAlarm(a.getString("id"), a.getString("label"), a.getString("text"), a.getLong("time"), a.getBoolean("test"))
        }, root.getString("session").ifEmpty { null })
    }
}
