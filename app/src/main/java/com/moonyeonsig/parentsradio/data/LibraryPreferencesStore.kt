package com.moonyeonsig.parentsradio.data

import android.content.Context

/**
 * 노래별 설정(애창곡 · 듣지 않기)을 휴대폰에 저장한다.
 *
 * 보관함 종류([LibraryKind])마다 SharedPreferences 파일이 따로 있어서,
 * 트로트의 애창곡과 불경의 즐겨찾기가 서로 섞이지 않는다.
 * 트로트는 v1.2.0 에서 쓰던 파일 이름(`trot_preferences`)과 키를 그대로 쓴다.
 *
 * 노래를 구분하는 값은 [TrotSong.id] 와 같은 파일 절대 경로를 쓴다.
 * 앱을 껐다 켜거나 업데이트로 덮어 설치해도 그대로 남는다.
 */
class LibraryPreferencesStore(
    context: Context,
    kind: LibraryKind = LibraryKind.TROT
) {

    private val prefs = context.applicationContext
        .getSharedPreferences(kind.preferencesName, Context.MODE_PRIVATE)

    /** 애창곡으로 등록한 노래 ID 목록 */
    fun favoriteIds(): Set<String> = prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()

    /** 듣지 않기로 설정한 노래 ID 목록 */
    fun hiddenIds(): Set<String> = prefs.getStringSet(KEY_HIDDEN, emptySet())?.toSet() ?: emptySet()

    fun isFavorite(id: String): Boolean = favoriteIds().contains(id)

    fun isHidden(id: String): Boolean = hiddenIds().contains(id)

    fun setFavorite(id: String, favorite: Boolean) {
        updateSet(KEY_FAVORITES, id, favorite)
    }

    fun setHidden(id: String, hidden: Boolean) {
        updateSet(KEY_HIDDEN, id, hidden)
    }

    /** 노래를 지웠을 때 그 노래의 애창곡·듣지 않기 기록도 함께 지운다. */
    fun removeSong(id: String) {
        val favorites = favoriteIds()
        val hidden = hiddenIds()
        if (favorites.contains(id)) updateSet(KEY_FAVORITES, id, false)
        if (hidden.contains(id)) updateSet(KEY_HIDDEN, id, false)
    }

    /** 모든 노래를 지웠을 때 기록을 모두 비운다. */
    fun clear() {
        prefs.edit().remove(KEY_FAVORITES).remove(KEY_HIDDEN).apply()
    }

    private fun updateSet(key: String, id: String, add: Boolean) {
        // SharedPreferences 가 돌려주는 Set 은 직접 고치면 안 되므로 복사해서 저장한다.
        val current = HashSet(prefs.getStringSet(key, emptySet()) ?: emptySet())
        val changed = if (add) current.add(id) else current.remove(id)
        if (changed) {
            prefs.edit().putStringSet(key, current).apply()
        }
    }

    companion object {
        // 키 이름은 트로트(v1.2.0)와 그대로 같다. 파일 이름은 [LibraryKind] 가 나눈다.
        private const val KEY_FAVORITES = "favorite_song_ids"
        private const val KEY_HIDDEN = "hidden_song_ids"
    }
}
