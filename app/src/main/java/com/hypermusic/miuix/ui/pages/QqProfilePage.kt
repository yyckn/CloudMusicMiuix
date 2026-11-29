package com.hypermusic.miuix.ui.pages
import com.hypermusic.miuix.ui.components.PageBackButton
import com.hypermusic.miuix.ui.components.pageViewportTopInset
import com.hypermusic.miuix.ui.components.pageScrollTopInset

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import com.hypermusic.miuix.ui.navigation.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import com.hypermusic.miuix.ui.components.AsyncImage
import com.hypermusic.miuix.data.api.QqMusicApi
import com.hypermusic.miuix.ui.FeedBottomPads
import com.hypermusic.miuix.ui.components.BlurredBar
import com.hypermusic.miuix.ui.components.pageLayerBackdrop
import com.hypermusic.miuix.ui.components.rememberPageBlurBackdrop
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
fun QqProfilePage(onBackClick: () -> Unit, onLogout: () -> Unit, selectedAccountId: String? = null) {
    val context = LocalContext.current
    val accountId = selectedAccountId ?: QqMusicApi.dataAccountId
    val account = QqMusicApi.accounts.find { it.credential.musicId == accountId }
    var profile by remember(accountId) { mutableStateOf<QqMusicApi.UserProfile?>(null) }
    var loading by remember(accountId) { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember(accountId) { mutableStateOf<String?>(null) }
    var showLogout by remember { mutableStateOf(false) }
    var showCredentialQr by remember { mutableStateOf(false) }
    val scrollBehavior = MiuixScrollBehavior()
    val refreshState = rememberPullToRefreshState()
    val backdrop = rememberPageBlurBackdrop()
    val fileSaver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val result = runCatching {
                val credential = QqMusicApi.exportCredential(accountId) ?: error("账号已退出")
                val output = context.contentResolver.openOutputStream(uri) ?: error("无法打开文件")
                output.use { it.write(credential.toByteArray(Charsets.UTF_8)) }
            }
            Toast.makeText(context, if (result.isSuccess) "保存成功" else "保存失败：${result.exceptionOrNull()?.message}", Toast.LENGTH_SHORT).show()
        }
    }
    BackHandler { onBackClick() }
    LaunchedEffect(accountId) {
        if (accountId != null) {
            QqMusicApi.getProfile(accountId).fold({ profile = it; error = null }, { error = it.message ?: "获取资料失败" })
        }
        loading = false
    }
    LaunchedEffect(refreshing) {
        if (refreshing) {
            QqMusicApi.getProfile(accountId).fold({ profile = it; error = null }, { error = it.message ?: "刷新失败" })
            refreshing = false
        }
    }
    Scaffold(topBar = {
        BlurredBar(backdrop = backdrop) {
            TopAppBar(title = "我的资料", largeTitle = "我的资料", scrollBehavior = scrollBehavior,
                color = if (backdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface,
                defaultWindowInsetsPadding = false,
                navigationIcon = { PageBackButton(onClick = { onBackClick() }) },
                actions = {
                    CredentialExportMenu(
                        onShareQr = { showCredentialQr = true },
                        onCopy = {
                            QqMusicApi.exportCredential(accountId)?.let { credential ->
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("login_credentials", credential))
                                Toast.makeText(context, "已复制到剪贴板", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onSaveFile = { fileSaver.launch("qqmusic-loginkey.json") },
                    )
                })
        }
    }) { padding ->
        PullToRefresh(isRefreshing = refreshing, onRefresh = { refreshing = true }, pullToRefreshState = refreshState,
            contentPadding = PaddingValues(top = pageScrollTopInset(padding.calculateTopPadding())),
            topAppBarScrollBehavior = scrollBehavior,
            refreshTexts = listOf("继续下拉以刷新", "松手后刷新", "正在刷新...", "刷新成功"),
            modifier = Modifier.padding(top = pageViewportTopInset(padding.calculateTopPadding())).pageLayerBackdrop(backdrop)) {
            LazyColumn(modifier = Modifier.fillMaxSize().overScrollVertical().nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(top = pageScrollTopInset(padding.calculateTopPadding()), bottom = FeedBottomPads.None), overscrollEffect = null) {
                item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        AsyncImage(model = profile?.avatarUrl ?: account?.avatarUrl, contentDescription = "头像",
                            modifier = Modifier.size(80.dp).clip(RoundedCornerShape(40.dp)), contentScale = ContentScale.Crop,
                            error = com.hypermusic.miuix.ui.components.rememberMusicImageFallbackPainter())
                        Spacer(Modifier.height(12.dp))
                        Text(profile?.name ?: account?.name.orEmpty(), fontSize = 20.sp,
                            fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurface)
                        account?.let {
                            Spacer(Modifier.height(6.dp))
                            com.hypermusic.miuix.ui.components.AccountLoginTag(if (it.credential.loginType == 1) "微信登录" else "QQ登录")
                        }
                        if (profile?.isVip == true) {
                            Spacer(Modifier.height(6.dp))
                            Box(Modifier.clip(RoundedCornerShape(4.dp)).background(MiuixTheme.colorScheme.primary.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)) {
                                Text(profile?.vipName ?: "VIP", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MiuixTheme.colorScheme.primary)
                            }
                        }
                        if (loading) { Spacer(Modifier.height(8.dp)); InfiniteProgressIndicator() }
                        error?.let { Text(it, modifier = Modifier.padding(12.dp), color = MiuixTheme.colorScheme.error) }
                    }
                }
                item { SmallTitle("基本信息") }
                item {
                    Card(Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
                        BasicComponent(title = "用户ID", summary = profile?.userId ?: accountId.orEmpty())
                        BasicComponent(title = "会员状态", summary = when (profile?.isVip) {
                            true -> profile?.vipName ?: "VIP"
                            false -> "未开通"
                            null -> "暂不可用"
                        })
                        profile?.vipLevel?.takeIf { profile?.isVip == true }?.let { BasicComponent(title = "会员等级", summary = "Lv.$it") }
                        profile?.vipExpires?.takeIf { profile?.isVip == true }?.let { expiry ->
                            val seconds = expiry.toLongOrNull()
                            val formatted = if (seconds != null && seconds in 1_000_000_000L..9_999_999_999L)
                                java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date(seconds * 1000))
                            else expiry
                            BasicComponent(title = "会员到期时间", summary = formatted)
                        }
                    }
                }
                profile?.signature?.let { signature ->
                    item { SmallTitle("个人信息") }
                    item { Card(Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
                        BasicComponent(title = "简介", summary = signature)
                    } }
                }
                item {
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = { showLogout = true }, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        colors = ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.error, contentColor = MiuixTheme.colorScheme.onError)) {
                        Text("退出登录", color = MiuixTheme.colorScheme.onError)
                    }
                }
            }
        }
        com.hypermusic.miuix.ui.scan.ShareCredentialQrSheet(showCredentialQr, "qq",
            accountId = accountId) { showCredentialQr = false }
        OverlayDialog(show = showLogout, title = "退出登录", summary = "确定要退出当前QQ音乐账号吗？",
            onDismissRequest = { showLogout = false }, content = {
                Row(horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(text = "取消", onClick = { showLogout = false }, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(20.dp))
                    TextButton(text = "确定", onClick = { showLogout = false; onLogout() }, modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary())
                }
            })
    }
}
