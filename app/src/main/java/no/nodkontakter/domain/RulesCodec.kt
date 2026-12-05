package no.nodkontakter.domain

import java.io.*
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.Base64

/** Versioned local format, independent of Android and JSON platform stubs. */
object RulesCodec {
    private fun pack(block: DataOutputStream.() -> Unit): String {
        val buffer = ByteArrayOutputStream()
        DataOutputStream(buffer).use { it.block() }
        return Base64.getEncoder().encodeToString(buffer.toByteArray())
    }
    private fun <T> unpack(value: String, block: DataInputStream.() -> T): T {
        require(value.length <= 1_000_000)
        return DataInputStream(ByteArrayInputStream(Base64.getDecoder().decode(value))).use {
            val result = it.block(); require(it.available() == 0); result
        }
    }
    private fun DataInputStream.count(max: Int = 1000): Int = readInt().also { require(it in 0..max) }
    fun encode(config: RuleConfiguration): String = pack {
        // Preserve the exact v1 format unless a contact owns a daily window.
        val version = if (config.contacts.values.any { it.dailyQuiet != null }) 2 else 1
        writeInt(version)
        writeUTF(config.global.mode.name); writeInt(config.global.minutes)
        writeBoolean(config.global.quietEnabled); writeBoolean(config.global.ignoreQuiet)
        writeInt(config.periods.size)
        config.periods.sortedBy { it.id }.forEach {
            writeUTF(it.id); writeUTF(it.name); writeBoolean(it.enabled)
            writeInt(it.start.toSecondOfDay()); writeInt(it.end.toSecondOfDay())
            writeInt(it.days.sumOf { day -> 1 shl (day.value - 1) })
        }
        writeInt(config.contacts.size)
        config.contacts.toSortedMap().forEach { (number, rule) ->
            writeUTF(number); writeBoolean(rule.enabled); writeUTF(rule.mode?.name ?: "")
            writeInt(rule.minutes ?: 0); writeUTF(rule.quietPolicy.name)
            writeInt(rule.quietIds.size); rule.quietIds.sorted().forEach { writeUTF(it) }
            if (version >= 2) {
                writeBoolean(rule.dailyQuiet != null)
                rule.dailyQuiet?.let { writeInt(it.start.toSecondOfDay()); writeInt(it.end.toSecondOfDay()) }
            }
        }
    }
    fun decode(value: String): RuleConfiguration = unpack(value) {
        val version = readInt().also { require(it in 1..2) }
        val mode = RingMode.valueOf(readUTF())
        val minutes = readInt().also { require(it in repeatIntervals) }
        val global = GlobalRules(mode, minutes, readBoolean(), readBoolean())
        val periods = List(count(128)) {
            val id = readUTF().also { require(it.isNotBlank()) }; val name = readUTF()
            val enabled = readBoolean()
            val start = LocalTime.ofSecondOfDay(readInt().toLong())
            val end = LocalTime.ofSecondOfDay(readInt().toLong())
            val mask = readInt().also { require(it in 1..127) }
            QuietPeriod(id, name, DayOfWeek.entries.filter { mask and (1 shl (it.value - 1)) != 0 }.toSet(), start, end, enabled)
        }
        require(periods.distinctBy { it.id }.size == periods.size)
        val contacts = List(count()) {
            val number = readUTF()
            val enabled = readBoolean(); val contactMode = readUTF().takeIf(String::isNotEmpty)?.let(RingMode::valueOf)
            val interval = readInt().let { if (it == 0) null else it.also { v -> require(v in repeatIntervals) } }
            val policy = QuietPolicy.valueOf(readUTF()); val ids = List(count(128)) { readUTF() }.toSet()
            val daily = if (version >= 2 && readBoolean()) DailyQuietPeriod(
                LocalTime.ofSecondOfDay(readInt().toLong()), LocalTime.ofSecondOfDay(readInt().toLong())) else null
            number to ContactRules(enabled, contactMode, interval, policy, ids, daily)
        }.toMap()
        RuleConfiguration(global, contacts, periods)
    }
    fun encodeRepeat(state: RepeatState): String = pack {
        writeInt(1); writeInt(state.boot); writeUTF(state.policy)
        writeInt(state.first.size); state.first.toSortedMap().forEach { (key, time) -> writeUTF(key); writeLong(time) }
        writeInt(state.seen.size); state.seen.toSortedMap().forEach { (key, time) -> writeUTF(key); writeLong(time) }
    }
    fun decodeRepeat(value: String): RepeatState = unpack(value) {
        require(readInt() == 1); val boot = readInt(); val policy = readUTF()
        val first = List(count()) { readUTF() to readLong() }.toMap()
        val seen = List(count(MAX_SEEN_EVENTS)) { readUTF() to readLong() }.toMap()
        RepeatState(boot, policy, first, seen)
    }
}
