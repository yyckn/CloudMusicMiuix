package com.hypermusic.miuix.ui.pages

internal fun qishuiAccountName(nickname: String, accountId: String): String =
    nickname.trim().takeIf { it.isNotEmpty() && it != accountId.trim() } ?: "汽水音乐账号"

internal fun accountOptionLabels(accounts: List<AccountInfo>, showUserId: Boolean = true): List<String> {
    // QQ 和微信账号的数据互相独立，登录类型本身已经可以区分同名账号。
    fun identity(account: AccountInfo) = account.nickname to account.loginLabel?.removeSuffix("登录")
    val counts = accounts.groupingBy(::identity).eachCount()
    val positions = mutableMapOf<Pair<String, String?>, Int>()
    return accounts.map { account ->
        buildString {
            append(account.nickname)
            account.loginLabel?.let { append("（${it.removeSuffix("登录")}）") }
            if ((counts[identity(account)] ?: 0) > 1) {
                if (showUserId) {
                    val id = account.userId
                    append("（ID：${if (id.length > 4) "**${id.takeLast(4)}" else id}）")
                } else {
                    val key = identity(account)
                    val position = positions.getOrDefault(key, 0) + 1
                    positions[key] = position
                    append("（账号 $position）")
                }
            }
        }
    }
}
