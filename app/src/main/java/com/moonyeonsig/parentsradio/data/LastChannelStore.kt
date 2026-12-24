package com.moonyeonsig.parentsradio.data

import android.content.Context

/**
 * 마지막으로 들은 채널 ID를 SharedPreferences 에 저장합니다.
 * 앱을 다시 열면 이 채널이 선택된 상태로 시작해서, 큰 버튼 하나만 누르면 이어 들을 수 있습니다.
 */
class LastChannelStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var lastChannelId: String?
        get() = prefs.getString(KEY_LAST_CHANNEL_ID, null)
        set(value) {
            prefs.edit().putString(KEY_LAST_CHANNEL_ID, value).apply()
        }

    companion object {
        private const val PREFS_NAME = "parents_radio_prefs"
        private const val KEY_LAST_CHANNEL_ID = "last_channel_id"
    }
}
