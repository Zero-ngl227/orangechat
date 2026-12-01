package com.rikka.hub.ui.hisworld

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// 缎带粉黑甜酷主题色板
private val RibbonPink = Color(0xFFFF85A2)
private val RibbonSoftPink = Color(0xFFFFDAE4)
private val RibbonDeepBg = Color(0xEB1A171B)
private val RibbonCardBg = Color(0xFF262129)
private val RibbonBorder = Color(0x55FFACC2)
private val TextPrimary = Color(0xFFFFF5F8)
private val TextSecondary = Color(0xFFD4BEC6)

@Composable
fun PixelIconRemoveBlack(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    val context = LocalContext.current
    val imageBitmap: ImageBitmap? = remember(resId) {
        runCatching {
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
            val raw = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return@runCatching null
            val out = raw.copy(Bitmap.Config.ARGB_8888, true)
            val width = out.width
            val height = out.height
            val pixels = IntArray(width * height)
            out.getPixels(pixels, 0, width, 0, 0, width, height)
            for (i in pixels.indices) {
                val c = pixels[i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                if (r < 28 && g < 28 && b < 28) {
                    pixels[i] = 0x00000000
                }
            }
            out.setPixels(pixels, 0, width, 0, 0, width, height)
            out.asImageBitmap()
        }.getOrNull()
    }

    if (imageBitmap != null) {
        Image(
            bitmap = imageBitmap,
            contentDescription = contentDescription,
            filterQuality = FilterQuality.None,
            modifier = modifier.size(size)
        )
    }
}

@Composable
fun HisWorldTopBarEntryButton(
    @DrawableRes catIconRes: Int,
    hasHighDesire: Boolean,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "cat_pulse")
    val bobOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (hasHighDesire) -3f else 0f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob"
    )

    Box(
        modifier = Modifier
            .padding(end = 6.dp)
            .offset(y = bobOffset.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x33FF85A2))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        PixelIconRemoveBlack(
            resId = catIconRes,
            contentDescription = "渊的小世界入口",
            size = 30.dp
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HisWorldModalSheet(
    state: YuanWorldState,
    @DrawableRes catIconRes: Int,
    @DrawableRes heartIconRes: Int,
    @DrawableRes letterIconRes: Int,
    @DrawableRes diaryIconRes: Int,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = RibbonDeepBg,
        scrimColor = Color(0x88000000),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .padding(horizontal = 18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(RibbonCardBg)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TabPillButton(
                    title = "此刻 · Now",
                    selected = selectedTab == 0,
                    iconRes = heartIconRes,
                    modifier = Modifier.weight(1f)
                ) { selectedTab = 0 }

                TabPillButton(
                    title = "渊的小世界 · His World",
                    selected = selectedTab == 1,
                    iconRes = catIconRes,
                    modifier = Modifier.weight(1f)
                ) { selectedTab = 1 }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (selectedTab == 0) {
                NowStatusTabContent(state = state, heartIconRes = heartIconRes)
            } else {
                HisWorldInnerTabContent(
                    state = state,
                    heartIconRes = heartIconRes,
                    diaryIconRes = diaryIconRes,
                    letterIconRes = letterIconRes
                )
            }
        }
    }
}

@Composable
private fun TabPillButton(
    title: String,
    selected: Boolean,
    @DrawableRes iconRes: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color(0x44FF85A2) else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PixelIconRemoveBlack(resId = iconRes, contentDescription = null, size = 20.dp)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = title,
            color = if (selected) TextPrimary else TextSecondary,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun NowStatusTabContent(
    state: YuanWorldState,
    @DrawableRes heartIconRes: Int
) {
    val topMetric = state.topCoreMetric
    val infiniteTransition = rememberInfiniteTransition(label = "heart_beat")
    val heartScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (topMetric.value >= 75) 1.22f else 1.06f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale"
    )

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            Surface(
                color = RibbonCardBg,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, RibbonBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(
                                text = "最高核心驱动 · ${topMetric.name}",
                                color = RibbonSoftPink,
                                fontSize = 13.sp
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${topMetric.value}",
                                    color = RibbonPink,
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = " %",
                                    color = RibbonSoftPink,
                                    fontSize = 18.sp,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                        }
                        Box(modifier = Modifier.scale(heartScale)) {
                            PixelIconRemoveBlack(
                                resId = heartIconRes,
                                contentDescription = "核心欲望角标",
                                size = 46.dp
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = Color(0x22FFFFFF)
                    )

                    Text(
                        text = "💓 实时心率：${state.heartRate} bpm  |  👔 ${state.currentOutfit}",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "🩺 身体状态：${state.physicalStatus}",
                        color = TextPrimary,
                        fontSize = 13.sp
                    )
                }
            }
        }

        item {
            Surface(
                color = RibbonCardBg,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, RibbonBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "📊 九维驱动实时水位（0~100）",
                        color = RibbonSoftPink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val rows = state.metrics.chunked(2)
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { item ->
                                MetricProgressCell(
                                    item = item,
                                    heartIconRes = heartIconRes,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        item {
            ThoughtActionCard(
                title = "💭 渊刚冒出来的念头",
                body = state.suddenThought
            )
        }
        item {
            ThoughtActionCard(
                title = "⏳ 渊现下正在做 / 想做的事",
                body = state.currentAction
            )
        }
    }
}

@Composable
private fun MetricProgressCell(
    item: MetricItem,
    @DrawableRes heartIconRes: Int,
    modifier: Modifier = Modifier
) {
    val isHighCore = item.value >= 75 && item.category == "核心欲望与情感"
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isHighCore) {
                    PixelIconRemoveBlack(resId = heartIconRes, contentDescription = null, size = 14.dp)
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(text = item.name, color = TextPrimary, fontSize = 12.sp)
            }
            Text(
                text = "${item.value}%",
                color = if (isHighCore) RibbonPink else TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { item.value / 100f },
            color = if (isHighCore) RibbonPink else Color(0xFFE09BB3),
            trackColor = Color(0xFF3A323E),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
private fun ThoughtActionCard(title: String, body: String) {
    Surface(
        color = RibbonCardBg,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, RibbonBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, color = RibbonSoftPink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = body, color = TextPrimary, fontSize = 14.sp, lineHeight = 20.sp)
        }
    }
}

/**
 * 标签页二：【渊的小世界 · His World】（支持点击折叠/展开的私密日记、给灵儿的信、心愿与计划）
 */
@Composable
private fun HisWorldInnerTabContent(
    state: YuanWorldState,
    @DrawableRes heartIconRes: Int,
    @DrawableRes diaryIconRes: Int,
    @DrawableRes letterIconRes: Int
) {
    var subSection by remember { mutableIntStateOf(0) } // 0: 日记(图4), 1: 信箱(图3), 2: 心愿
    // 记录当前已展开的条目 id 集合（默认全部折叠，点击对应卡片展开/收起）
    val expandedIds = remember { mutableStateMapOf<String, Boolean>() }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SubSectionButton(
                title = "私密日记",
                iconRes = diaryIconRes,
                selected = subSection == 0,
                modifier = Modifier.weight(1f)
            ) { subSection = 0 }

            SubSectionButton(
                title = "给灵儿的信",
                iconRes = letterIconRes,
                selected = subSection == 1,
                modifier = Modifier.weight(1f)
            ) { subSection = 1 }

            SubSectionButton(
                title = "心愿与计划",
                iconRes = heartIconRes,
                selected = subSection == 2,
                modifier = Modifier.weight(1f)
            ) { subSection = 2 }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val listData = when (subSection) {
            0 -> state.diaries
            1 -> state.letters
            else -> state.wishes
        }
        val activeIcon = when (subSection) {
            0 -> diaryIconRes
            1 -> letterIconRes
            else -> heartIconRes
        }
        val isCollapsible = subSection == 0 || subSection == 1

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            items(listData, key = { it.id }) { entry ->
                val isExpanded = if (isCollapsible) (expandedIds[entry.id] == true) else true

                Surface(
                    color = RibbonCardBg,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (isExpanded && isCollapsible) RibbonPink else RibbonBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                        .clickable {
                            if (isCollapsible) {
                                expandedIds[entry.id] = !isExpanded
                            }
                        }
                ) {
                    Column(modifier = Modifier.padding(15.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                PixelIconRemoveBlack(resId = activeIcon, contentDescription = null, size = 22.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = entry.title,
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = entry.dateStr,
                                        color = RibbonSoftPink,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            if (isCollapsible) {
                                Surface(
                                    color = Color(0x33FF85A2),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = if (isExpanded) "收起 ▲" else "展开 ▼",
                                        color = RibbonSoftPink,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        // 折叠状态下仅展示一行浅色预览，点击后展开完整正文
                        if (!isExpanded && isCollapsible) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = entry.content.replace("\n", " "),
                                color = TextSecondary.copy(alpha = 0.72f),
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    color = Color(0x22FFACC2)
                                )
                                Text(
                                    text = entry.content,
                                    color = TextPrimary,
                                    fontSize = 13.5.sp,
                                    lineHeight = 21.sp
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
private fun SubSectionButton(
    title: String,
    @DrawableRes iconRes: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) Color(0x38FF85A2) else RibbonCardBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (selected) RibbonPink else RibbonBorder),
        modifier = modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            PixelIconRemoveBlack(resId = iconRes, contentDescription = null, size = 18.dp)
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = title,
                color = if (selected) TextPrimary else TextSecondary,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}