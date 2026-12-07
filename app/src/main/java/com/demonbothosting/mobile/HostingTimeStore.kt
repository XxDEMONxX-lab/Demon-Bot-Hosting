package com.demonbothosting.mobile

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate

object HostingTimeStore {
    const val REWARD_MINUTES = 240
    const val MAX_ADS_PER_DAY = 6
    const val MAX_EARNED_MINUTES_PER_DAY = 1440L
    private const val PREFS = "hosting_time"
    private const val DAY = "day"
    private const val ADS = "ads"
    private const val EARNED = "earned_ms"
    private const val BALANCE = "balance_ms"
    private const val ACTIVE_SINCE = "active_since"

    data class Snapshot(val remainingMs: Long, val adsToday: Int, val earnedMinutes: Long, val canWatch: Boolean)

    @Synchronized fun snapshot(context: Context): Snapshot {
        val p = prefs(context)
        resetDay(p)
        val earned = p.getLong(EARNED, 0L)
        val ads = p.getInt(ADS, 0)
        return Snapshot(balance(p), ads, earned / 60_000L,
            ads < MAX_ADS_PER_DAY && earned + REWARD_MINUTES * 60_000L <= MAX_EARNED_MINUTES_PER_DAY * 60_000L)
    }

    @Synchronized fun grantReward(context: Context): Boolean {
        val p = prefs(context)
        resetDay(p)
        val ads = p.getInt(ADS, 0)
        val earned = p.getLong(EARNED, 0L)
        val reward = REWARD_MINUTES * 60_000L
        if (ads >= MAX_ADS_PER_DAY || earned + reward > MAX_EARNED_MINUTES_PER_DAY * 60_000L) return false
        p.edit().putInt(ADS, ads + 1).putLong(EARNED, earned + reward)
            .putLong(BALANCE, balance(p) + reward).apply()
        return true
    }

    @Synchronized fun begin(context: Context) {
        val p = prefs(context)
        if (p.getLong(ACTIVE_SINCE, 0L) != 0L) return
        check(balance(p) > 0L) { "Hosting time is empty. Watch a rewarded ad to add 240 minutes." }
        p.edit().putLong(ACTIVE_SINCE, System.currentTimeMillis()).apply()
    }

    @Synchronized fun end(context: Context) {
        val p = prefs(context)
        val started = p.getLong(ACTIVE_SINCE, 0L)
        if (started == 0L) return
        val elapsed = (System.currentTimeMillis() - started).coerceAtLeast(0L)
        p.edit().putLong(BALANCE, (p.getLong(BALANCE, 0L) - elapsed).coerceAtLeast(0L))
            .putLong(ACTIVE_SINCE, 0L).apply()
    }

    @Synchronized fun remaining(context: Context): Long = balance(prefs(context))
    @Synchronized fun hasTime(context: Context): Boolean = remaining(context) > 0L

    private fun balance(p: SharedPreferences): Long {
        val stored = p.getLong(BALANCE, 0L)
        val started = p.getLong(ACTIVE_SINCE, 0L)
        return if (started == 0L) stored else
            (stored - (System.currentTimeMillis() - started).coerceAtLeast(0L)).coerceAtLeast(0L)
    }

    private fun resetDay(p: SharedPreferences) {
        val today = LocalDate.now().toString()
        if (p.getString(DAY, null) != today) {
            p.edit().putString(DAY, today).putInt(ADS, 0).putLong(EARNED, 0L).apply()
        }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
