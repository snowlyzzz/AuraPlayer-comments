// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import btm.m.auraplayer.AuraViewModel
import btm.m.auraplayer.data.NeteaseApi
import btm.m.auraplayer.data.Song
import btm.m.auraplayer.data.netease
import btm.m.auraplayer.ui.Artwork
import btm.m.auraplayer.ui.AuraActionSheet
import btm.m.auraplayer.ui.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val COMMENT_PAGE_SIZE = 20

@Composable
internal fun SongCommentsSheet(
    model: AuraViewModel,
    song: Song,
    show: Boolean,
    dismiss: () -> Unit,
    expressive: PlayerExpressiveColors? = null,
) {
    var hot by remember(song.key) { mutableStateOf<List<NeteaseApi.SongComment>>(emptyList()) }
    var latest by remember(song.key) { mutableStateOf<List<NeteaseApi.SongComment>>(emptyList()) }
    var total by remember(song.key) { mutableIntStateOf(0) }
    var offset by remember(song.key) { mutableIntStateOf(0) }
    var hasMore by remember(song.key) { mutableStateOf(false) }
    var loading by remember(song.key) { mutableStateOf(false) }
    var loaded by remember(song.key) { mutableStateOf(false) }
    var failed by remember(song.key) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    fun load(reset: Boolean) {
        if (loading || !song.netease || song.id <= 0L) return
        if (!reset && loaded && !hasMore) return
        val requestOffset = if (reset) 0 else offset
        loading = true
        failed = false
        scope.launch {
            try {
                val page = model.app.api.songComments(song.id, requestOffset, COMMENT_PAGE_SIZE)
                if (reset) {
                    hot = page.hot
                    latest = page.latest
                } else {
                    latest = (latest + page.latest).distinctBy { it.id }
                }
                total = page.total
                offset = requestOffset + page.latest.size
                hasMore = page.more && page.latest.isNotEmpty()
                loaded = true
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failed = true
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(show, song.key) {
        if (show && song.netease && !loaded && !loading) load(reset = true)
    }
    LaunchedEffect(listState, hasMore, loading, latest.size) {
        snapshotFlow {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= info.totalItemsCount - 3
        }.distinctUntilChanged().collect { nearEnd ->
            if (nearEnd && show && hasMore && !loading) load(reset = false)
        }
    }

    AuraActionSheet(
        show = show,
        onDismissRequest = dismiss,
        title = if (total > 0) {
            "${tr("song_comments", "评论")} · $total"
        } else {
            tr("song_comments", "评论")
        },
        initiallyExpanded = true,
        contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
        containerColor = expressive?.surfaceContainerLow ?: Color.Unspecified,
        showCloseButton = true,
    ) {
        when {
            !song.netease -> {
                Box(
                    Modifier.fillMaxWidth().height(180.dp).padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        tr("comments_netease_only", "评论区仅支持网易云歌曲"),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 15.sp,
                    )
                }
            }
            failed && !loaded -> {
                Column(
                    Modifier.fillMaxWidth().height(180.dp).padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        tr("comments_load_failed", "评论加载失败，请检查网络"),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 15.sp,
                    )
                    Text(
                        tr("retry", "重试"),
                        color = MiuixTheme.colorScheme.primary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 14.dp).clickable { load(reset = true) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
            loading && !loaded -> {
                Box(
                    Modifier.fillMaxWidth().height(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        tr("loading", "加载中…"),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 15.sp,
                    )
                }
            }
            loaded && hot.isEmpty() && latest.isEmpty() -> {
                Box(
                    Modifier.fillMaxWidth().height(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        tr("comments_empty", "暂无评论"),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 15.sp,
                    )
                }
            }
            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().height(560.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    if (hot.isNotEmpty()) {
                        item(key = "hot-title") {
                            CommentSectionTitle(tr("hot_comments", "热门评论"))
                        }
                        items(hot, key = { "hot-${it.id}" }) { comment ->
                            SongCommentRow(comment)
                        }
                    }
                    if (latest.isNotEmpty()) {
                        item(key = "latest-title") {
                            CommentSectionTitle(tr("latest_comments", "最新评论"))
                        }
                        items(latest, key = { "latest-${it.id}" }) { comment ->
                            SongCommentRow(comment)
                        }
                    }
                    item(key = "footer") {
                        Box(
                            Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                loading -> Text(
                                    tr("loading", "加载中…"),
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    fontSize = 13.sp,
                                )
                                failed -> Text(
                                    tr("comments_load_more_failed_retry", "加载失败，点击重试"),
                                    color = MiuixTheme.colorScheme.primary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.clickable { load(reset = false) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                                !hasMore && loaded -> Text(
                                    tr("comments_no_more", "没有更多了"),
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentSectionTitle(title: String) {
    Text(
        title,
        color = MiuixTheme.colorScheme.onSurface,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun SongCommentRow(comment: NeteaseApi.SongComment) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Artwork(
            comment.avatar,
            Modifier.size(38.dp),
            circular = true,
        )
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    comment.nickname.ifBlank { tr("netease_user", "网易云用户") },
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                if (comment.likedCount > 0) {
                    Text(
                        "♥ ${formatLikedCount(comment.likedCount)}",
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 12.sp,
                    )
                }
            }
            Text(
                comment.content,
                color = MiuixTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
            val meta = listOf(formatCommentTime(comment.time), comment.location)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    meta,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 5.dp),
                )
            }
        }
    }
}

private fun formatLikedCount(count: Int): String = when {
    count >= 100_000 -> "${count / 10_000}万"
    count >= 10_000 -> String.format(Locale.US, "%.1f万", count / 10_000f)
    else -> count.toString()
}

private fun formatCommentTime(time: Long): String {
    if (time <= 0L) return ""
    return SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date(time))
}
