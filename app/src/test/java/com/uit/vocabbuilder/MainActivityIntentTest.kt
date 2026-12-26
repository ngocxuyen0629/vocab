package com.uit.vocabbuilder

import android.content.Intent
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

/**
 * Từ widget gửi tới [MainActivity]. Chỉ gọi `create()` nên giao diện chưa dựng và từ vẫn đang chờ mở,
 * giống lúc còn ở màn Chào mừng.
 */
@RunWith(RobolectricTestRunner::class)
class MainActivityIntentTest {

    @Test
    fun widgetWordSurvivesRecreateWhileWaiting() {
        val first = save(widgetIntent(), restored = null)
        assertEquals("apple", first.getString("openWord"))

        assertEquals("apple", save(widgetIntent(), restored = first).getString("openWord"))
    }

    @Test
    fun relaunchFromRecents_ignoresOldWidgetWord() {
        val intent = widgetIntent().addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)

        assertNull(save(intent, restored = null).getString("openWord"))
    }

    private fun widgetIntent() =
        Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_WORD, "apple")

    private fun save(intent: Intent, restored: Bundle?): Bundle {
        val out = Bundle()
        Robolectric.buildActivity(MainActivity::class.java, intent).create(restored).saveInstanceState(out)
        return out
    }
}
