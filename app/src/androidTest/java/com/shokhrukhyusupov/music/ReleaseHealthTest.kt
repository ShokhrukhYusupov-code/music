package com.shokhrukhyusupov.music

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.util.Log
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test

@SdkSuppress(minSdkVersion = 30)
class ReleaseHealthTest {
    private fun report(version: Long, installed: Long, exits: List<Pair<Long, Int>>): String {
        val reasons = exits.filter { it.first >= installed }.map { it.second }
        val crashes = reasons.count {
            it == ApplicationExitInfo.REASON_CRASH || it == ApplicationExitInfo.REASON_CRASH_NATIVE
        }
        val hangs = reasons.count { it == ApplicationExitInfo.REASON_ANR }
        val decision = if (crashes + hangs > 0) "HOLD" else "NO_RECORDED_FAILURE"
        return "versionCode=$version crashes=$crashes anr=$hangs $decision"
    }

    @Test fun incidentDrill() {
        assertEquals("versionCode=1 crashes=1 anr=1 HOLD", report(1, 100, listOf(
            99L to ApplicationExitInfo.REASON_CRASH,
            100L to ApplicationExitInfo.REASON_CRASH_NATIVE,
            101L to ApplicationExitInfo.REASON_ANR,
            102L to ApplicationExitInfo.REASON_USER_REQUESTED,
        )))
    }

    @Test fun checkInstalledCandidate() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = context.packageName
        val pkg = context.packageManager.getPackageInfo(name, 0)
        val manager = requireNotNull(context.getSystemService(ActivityManager::class.java))
        val exits = manager.getHistoricalProcessExitReasons(name, 0, 0).map { it.timestamp to it.reason }
        val summary = report(pkg.longVersionCode, pkg.lastUpdateTime, exits)
        Log.i("MusicQaHealth", summary)
        assertEquals(summary, false, summary.endsWith(" HOLD"))
    }
}
