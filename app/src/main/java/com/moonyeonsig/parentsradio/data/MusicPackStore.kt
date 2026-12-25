package com.moonyeonsig.parentsradio.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * 음악 내려받기 주소 한 개.
 *
 * @param id 앱 안에서 구분하는 고유 ID
 * @param title 부모님이 보게 될 이름 (예: "트로트 100곡")
 * @param url 구글 드라이브 공유 링크 또는 ZIP 파일 직접 주소
 */
data class MusicPack(
    val id: String,
    val title: String,
    val url: String
)

/**
 * 등록해 둔 음악팩 주소를 SharedPreferences 에 저장한다.
 *
 * 보관함 종류([LibraryKind])마다 파일이 따로 있어서 트로트 음악팩 주소와 불경 음악팩 주소가
 * 서로 섞이지 않는다. 트로트는 v1.2.0 의 파일 이름을 그대로 쓴다.
 */
class MusicPackStore(
    context: Context,
    kind: LibraryKind = LibraryKind.TROT
) {

    private val prefs = context.applicationContext
        .getSharedPreferences(kind.packPreferencesName, Context.MODE_PRIVATE)

    fun load(): List<MusicPack> {
        val raw = prefs.getString(KEY_PACKS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = ArrayList<MusicPack>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("url").trim()
                if (url.isEmpty()) continue
                val title = obj.optString("title").trim().ifBlank { "음악팩" }
                val id = obj.optString("id").trim().ifBlank { "pack_${url.hashCode()}" }
                result.add(MusicPack(id = id, title = title, url = url))
            }
            result
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(packs: List<MusicPack>) {
        val arr = JSONArray()
        packs.forEach { pack ->
            val obj = JSONObject()
            obj.put("id", pack.id)
            obj.put("title", pack.title)
            obj.put("url", pack.url)
            arr.put(obj)
        }
        prefs.edit().putString(KEY_PACKS, arr.toString()).apply()
    }

    companion object {
        private const val KEY_PACKS = "music_packs_json"
    }
}
