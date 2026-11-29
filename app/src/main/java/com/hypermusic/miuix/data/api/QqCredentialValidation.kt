package com.hypermusic.miuix.data.api

import com.google.gson.JsonObject

internal class QqMusicCgiException(val code: Int, message: String) : IllegalStateException(message)

internal fun validateQqCredential(
    request: () -> JsonObject,
    requestWithSession: () -> JsonObject,
) {
    try {
        checkQqCredentialResponse(request())
    } catch (error: QqMusicCgiException) {
        if (error.code != 1000) throw credentialValidationError(error)
        try {
            checkQqCredentialResponse(requestWithSession())
        } catch (retry: QqMusicCgiException) {
            throw credentialValidationError(retry)
        }
    }
}

private fun checkQqCredentialResponse(data: JsonObject) {
    val code = data.get("code") ?: return
    val value = code.takeIf { it.isJsonPrimitive }?.asString?.toIntOrNull()
        ?: error("QQ音乐凭证校验返回了无效状态")
    if (value != 0) throw QqMusicCgiException(value, "QQ音乐凭证校验失败（$value）")
}

private fun credentialValidationError(error: QqMusicCgiException): IllegalStateException =
    when (error.code) {
        1000, 104400, 104401 -> IllegalStateException(
            "QQ音乐未能验证登录凭证（${error.code}）。请在原设备重新登录QQ音乐，再生成新的凭证二维码。",
            error,
        )
        else -> error
    }
