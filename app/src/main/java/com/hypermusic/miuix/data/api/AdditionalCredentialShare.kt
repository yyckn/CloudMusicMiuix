package com.hypermusic.miuix.data.api

import android.content.Context
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal object AdditionalCredentialShare {
    val platforms = mapOf(
        "bodian" to MusicPlatform.BODIAN,
        "kugou" to MusicPlatform.KUGOU,
        "qishui" to MusicPlatform.QISHUI,
    )

    fun export(context: Context, platform: String, accountId: String?): String {
        val provider = platforms.getValue(platform)
        val accounts = AdditionalAccounts(context, provider)
        val selected = accountId ?: accounts.dataId
        val account = accounts.accounts().firstOrNull { it.id == selected } ?: error("账号已退出")
        val json = JsonObject().apply {
            addProperty("platform", platform)
            when (provider) {
                MusicPlatform.BODIAN, MusicPlatform.KUGOU -> {
                    addProperty("userId", account.id)
                    addProperty("token", account.values["token"].orEmpty())
                    addProperty("nickname", account.nickname)
                    addProperty("avatar", account.avatar)
                }
                MusicPlatform.QISHUI -> {
                    val session = QishuiSessionStore(context).decode(account.values.getValue("session"))
                    addProperty("accessCode", session.accessCode)
                    addProperty("openId", session.openId)
                    addProperty("expiresAt", session.expiresAt)
                }
                else -> error("不支持的音乐平台")
            }
        }.toString()
        parse(platform, json)
        return json
    }

    fun parse(platform: String, raw: String): JsonObject {
        require(raw.length <= 16_384) { "账号凭证过长" }
        val data = JsonParser.parseString(raw).asJsonObject
        require(platform in platforms && data.text("platform") == platform) { "凭证与当前音乐平台不匹配" }
        if (platform == "qishui") {
            require(data.keySet().all { it in setOf("platform", "accessCode", "openId", "expiresAt") } &&
                data.text("accessCode").validToken() && data.text("expiresAt").toLongOrNull() != null
            ) { "汽水音乐凭证格式无效" }
        } else {
            require(data.keySet().all { it in setOf("platform", "userId", "token", "nickname", "avatar") } &&
                data.text("userId").matches(Regex("[1-9][0-9]{0,19}")) && data.text("token").validToken()
            ) { "账号凭证格式无效" }
        }
        return data
    }

    suspend fun importCredential(
        context: Context,
        platform: String,
        raw: String,
        replace: Boolean,
        enableMulti: Boolean,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val provider = platforms.getValue(platform)
            val data = parse(platform, raw)
            val account = when (provider) {
                MusicPlatform.BODIAN, MusicPlatform.KUGOU -> {
                    val id = data.text("userId")
                    val token = data.text("token")
                    val idField = if (provider == MusicPlatform.BODIAN) "uid" else "userid"
                    if (provider == MusicPlatform.BODIAN) {
                        val response = BodianClient(context).call(
                            "/api/service/collect/4/list",
                            mapOf("userId" to id, "pn" to "1", "rn" to "1"),
                            signed = true,
                            accountOverride = id to token,
                        )
                        check(response.has("data")) { "波点音乐未返回账号数据" }
                    } else {
                        val response = KugouClient(context).userPlaylistRequest(KugouAuth.Account(id, token), page = 1, size = 1)
                        check(response.text("status") == "1") { "酷狗音乐未确认登录凭证" }
                    }
                    val nickname = data.text("nickname")
                    val avatar = data.text("avatar").takeIf { it.startsWith("https://") || it.startsWith("http://") }.orEmpty()
                    AdditionalAccounts.Account(id, nickname, avatar,
                        mapOf(idField to id, "token" to token, "nickname" to nickname, "avatar" to avatar))
                }
                MusicPlatform.QISHUI -> importQishui(context, data)
                else -> error("不支持的音乐平台")
            }
            currentCoroutineContext().ensureActive()
            withContext(Dispatchers.Main) {
                AdditionalAccounts(context, provider).importAccount(account, replace, enableMulti)
            }
            account.nickname.ifBlank { "账号导入成功" }
        }
    }

    private fun importQishui(context: Context, data: JsonObject): AdditionalAccounts.Account {
        val expiry = data.text("expiresAt").toLong()
        check(expiry > System.currentTimeMillis()) { "汽水音乐登录凭证已过期，请重新登录后分享" }
        val client = QishuiClient(context)
        val accessCode = data.text("accessCode")
        val openId = data.text("openId")
        val guard = QishuiGuard.create()
        val ticket = client.exchangeTicket(accessCode, openId, guard.csr)
        val profile = client.authenticated("/me/info/", JsonObject(), guard.privateKey, ticket)
            .getAsJsonObject("my_info") ?: error("汽水音乐未返回账号资料")
        val id = profile.text("id")
        check(id.isNotBlank() && id.length <= 512 && id.none { it.isWhitespace() || it.isISOControl() }) {
            "汽水音乐账号标识无效"
        }
        val nickname = profile.text("nickname")
        val avatar = listOf("medium_avatar_url", "avatar_url", "thumb_avatar_url").firstNotNullOfOrNull { field ->
            profile.get(field)?.let { if (it.isJsonObject) QishuiCatalog.image(it.asJsonObject) else profile.text(field) }
                ?.takeIf { it.startsWith("https://") }
        }.orEmpty()
        val session = QishuiSessionStore.Session(client.deviceId, id, nickname, avatar, guard.privateKey,
            ticket.ticket, ticket.certificate, ticket.timestampSignature, accessCode, openId, expiry)
        return AdditionalAccounts.Account(id, nickname, avatar, mapOf("session" to QishuiSessionStore(context).encode(session)))
    }

    private fun JsonObject.text(key: String) = get(key)?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
    private fun String.validToken() = length in 1..4096 && all { it.code in 33..126 }
}
