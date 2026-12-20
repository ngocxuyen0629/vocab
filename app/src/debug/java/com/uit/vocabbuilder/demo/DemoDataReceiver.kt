package com.uit.vocabbuilder.demo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.uit.vocabbuilder.VocabApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Nạp dữ liệu demo bằng adb (lệnh đầy đủ ở docs/demo-data.md). Mặc định không đụng vào DB đã có dữ liệu;
 * thêm `--ez reset true` để xóa hết rồi nạp lại.
 */
class DemoDataReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as VocabApp
        val reset = intent.getBooleanExtra(EXTRA_RESET, false)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val message = try {
                when (DemoSeeder(app.database).seed(now = System.currentTimeMillis(), reset = reset)) {
                    SeedResult.SEEDED -> "Seeded demo data"
                    SeedResult.SKIPPED_NOT_EMPTY -> "Skipped: database is not empty, add --ez reset true to replace it"
                }
            } catch (e: Exception) {
                Log.e(TAG, "seed failed", e)
                "Failed: $e"
            }
            Log.i(TAG, message)
            // `am broadcast` in ra resultData.
            pending.resultData = message
            pending.finish()
        }
    }

    private companion object {
        const val TAG = "DemoData"
        const val EXTRA_RESET = "reset"
    }
}
