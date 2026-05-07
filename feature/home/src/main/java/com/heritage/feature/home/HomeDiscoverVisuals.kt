package com.heritage.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.luminance

object HomeDiscoverColors {
    val parchmentLight = Color(0xFFF6F1E8)
    val parchmentAlt = Color(0xFFF7F2EA)
    val charcoal = Color(0xFF1F2522)
    val secondarySage = Color(0xFF6F746E)
    val sage = Color(0xFF405C53)
    val mutedGreen = Color(0xFF536B63)
    val bronze = Color(0xFFA8794F)
    val cardWarm = Color(0xFFEFE8DC)
    val borderParchment = Color(0xFFD8D0C3)

    val parchmentDark = Color(0xFF232220)
    val cardDark = Color(0xFF2E2C29)
    val charcoalOnDark = Color(0xFFE8E4DE)
    val secondaryOnDark = Color(0xFF9A9E98)
}

@Composable
private fun isHomeDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun homeScreenBackgroundColor(): Color =
    if (isHomeDarkTheme()) HomeDiscoverColors.parchmentDark else HomeDiscoverColors.parchmentLight

@Composable
fun homePrimaryTextColor(): Color =
    if (isHomeDarkTheme()) HomeDiscoverColors.charcoalOnDark else HomeDiscoverColors.charcoal

@Composable
fun homeSecondaryTextColor(): Color =
    if (isHomeDarkTheme()) HomeDiscoverColors.secondaryOnDark else HomeDiscoverColors.secondarySage

@Composable
fun homeCardSurfaceColor(): Color =
    if (isHomeDarkTheme()) HomeDiscoverColors.cardDark else HomeDiscoverColors.cardWarm

@Composable
fun homeNavBarContainerColor(): Color {
    val base = if (isHomeDarkTheme()) HomeDiscoverColors.parchmentDark else HomeDiscoverColors.parchmentAlt
    return base.copy(alpha = 0.94f)
}

@Composable
fun homeNavBarBorderColor(): Color =
    HomeDiscoverColors.borderParchment.copy(alpha = if (isHomeDarkTheme()) 0.35f else 0.65f)

@Composable
fun PaperGrainOverlay(modifier: Modifier = Modifier) {
    val specks = remember {
        List(96) { i ->
            Triple(
                (i * 37 % 100) / 100f,
                (i * 19 % 100) / 100f,
                0.04f + (i % 5) * 0.012f
            )
        }
    }
    val ink = homePrimaryTextColor().copy(alpha = 0.028f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        specks.forEach { (nx, ny, a) ->
            drawCircle(
                color = ink.copy(alpha = a),
                radius = 1.1.dp.toPx(),
                center = Offset(nx * w, ny * h)
            )
        }
    }
}

@Composable
fun HomeExploreSectionHeader(onViewAll: () -> Unit) {
    val primary = homePrimaryTextColor()
    val sage = HomeDiscoverColors.sage
    val secondary = homeSecondaryTextColor()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
                    text = stringResource(R.string.home_world_archive_label),
            style = MaterialTheme.typography.labelMedium.copy(
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp
            ),
            color = sage.copy(alpha = 0.9f)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_explore_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.home_explore_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onViewAll,
                modifier = Modifier.padding(top = 2.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_view_all),
                    style = MaterialTheme.typography.labelLarge,
                    color = sage,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun PlacesNearbySectionHeader(onViewMap: () -> Unit) {
    val primary = homePrimaryTextColor()
    val secondary = homeSecondaryTextColor()
    val sage = HomeDiscoverColors.sage
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.home_nearby_title),
                style = MaterialTheme.typography.headlineMedium,
                color = primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.home_nearby_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = secondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        TextButton(onClick = onViewMap, shape = RoundedCornerShape(20.dp)) {
            Text(
                text = stringResource(R.string.home_view_map),
                style = MaterialTheme.typography.labelLarge,
                color = sage,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

private data class HomeLandmarkVisual(
    val id: String,
    val name: String,
    val location: String,
    val description: String,
    val category: String,
    val gradient: List<Color>,
    val imageRes: Int
)

private val homeLandmarkVisuals: List<HomeLandmarkVisual>
    get() = listOf(
        HomeLandmarkVisual(
            "1", "Eiffel Tower", "Paris, France", "Global icon of engineering.",
            "HERITAGE",
            listOf(Color(0xFF4A5860), Color(0xFF7D6E5F), Color(0xFFA3947A)),
            R.drawable.world_01
        ),
        HomeLandmarkVisual(
            "2", "Colosseum", "Rome, Italy", "Ancient amphitheater and landmark.",
            "WORLD",
            listOf(Color(0xFF554840), Color(0xFF6B5E52), Color(0xFF8A7F70)),
            R.drawable.world_02
        ),
        HomeLandmarkVisual(
            "3", "Great Wall", "China", "Historic defensive structure.",
            "ARCHIVE",
            listOf(Color(0xFF3D4A43), Color(0xFF5C6B61), Color(0xFF7D8579)),
            R.drawable.world_03
        ),
        HomeLandmarkVisual(
            "4", "Taj Mahal", "Agra, India", "Marble monument of love.",
            "HERITAGE",
            listOf(Color(0xFF4F5560), Color(0xFF6F727C), Color(0xFF9A9590)),
            R.drawable.world_04
        ),
        HomeLandmarkVisual(
            "5", "Pyramids of Giza", "Giza, Egypt", "Ancient world wonder.",
            "WORLD",
            listOf(Color(0xFF5A5345), Color(0xFF776A58), Color(0xFF9C8C72)),
            R.drawable.world_05
        )
    )

@Composable
private fun ScanCornerBrackets(
    modifier: Modifier = Modifier,
    color: Color,
    stroke: Float = 2f
) {
    val corner = 18.dp
    Canvas(modifier = modifier) {
        val len = corner.toPx()
        val inset = 10.dp.toPx()
        val w = size.width
        val h = size.height

        fun topLeft() {
            drawLine(color, Offset(inset, inset + len), Offset(inset, inset), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(color, Offset(inset, inset), Offset(inset + len, inset), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
        fun topRight() {
            drawLine(color, Offset(w - inset, inset + len), Offset(w - inset, inset), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(color, Offset(w - inset, inset), Offset(w - inset - len, inset), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
        fun bottomLeft() {
            drawLine(color, Offset(inset, h - inset - len), Offset(inset, h - inset), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(color, Offset(inset, h - inset), Offset(inset + len, h - inset), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
        fun bottomRight() {
            drawLine(color, Offset(w - inset, h - inset - len), Offset(w - inset, h - inset), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(color, Offset(w - inset, h - inset), Offset(w - inset - len, h - inset), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
        topLeft()
        topRight()
        bottomLeft()
        bottomRight()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeLandmarkCarousel() {
    val landmarks = remember { homeLandmarkVisuals }
    val lazyState = rememberLazyListState()
    val snapBehavior = rememberSnapFlingBehavior(lazyListState = lazyState)

    LazyRow(
        state = lazyState,
        flingBehavior = snapBehavior,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(landmarks, key = { it.id }) { item ->
            HomeLandmarkCard(item = item)
        }
    }
}

@Composable
private fun HomeLandmarkCard(item: HomeLandmarkVisual) {
    val shape = RoundedCornerShape(30.dp)
    val cardBg = homeCardSurfaceColor()
    Surface(
        modifier = Modifier
            .fillMaxWidth(0.86f)
            .height(232.dp)
            .shadow(
                elevation = 6.dp,
                shape = shape,
                spotColor = HomeDiscoverColors.sage.copy(alpha = 0.18f),
                ambientColor = Color.Black.copy(alpha = 0.06f)
            )
            .border(1.dp, HomeDiscoverColors.borderParchment.copy(alpha = 0.85f), shape)
            .clip(shape),
        shape = shape,
        color = cardBg,
        tonalElevation = 0.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = item.imageRes),
                contentDescription = item.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center
            )
            ScanCornerBrackets(
                Modifier.fillMaxSize(),
                Color.White.copy(alpha = 0.55f),
                stroke = 1.75f
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0f),
                                Color.Black.copy(alpha = 0.72f)
                            ),
                            startY = 0f,
                            endY = Float.POSITIVE_INFINITY
                        )
                    )
            )
            Text(
                text = item.category,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
                    .shadow(2.dp, RoundedCornerShape(6.dp))
                    .clip(RoundedCornerShape(6.dp))
                    .background(HomeDiscoverColors.bronze.copy(alpha = 0.35f))
                    .border(1.dp, HomeDiscoverColors.bronze.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp
                ),
                color = Color.White
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.location,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun archivalPlaceholderMesh(modifier: Modifier, seed: String, tone: Color) {
    val h = seed.hashCode()
    Canvas(modifier = modifier) {
        val rows = 5
        val cols = 6
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val jitter = ((h + r * 13 + c * 7) and 255) / 255f * 40f - 20f
                val cx = size.width * (c + 0.5f) / cols + jitter
                val cy = size.height * (r + 0.4f) / rows - jitter * 0.5f
                drawCircle(
                    color = tone.copy(alpha = 0.08f + (kotlin.math.abs(jitter) % 20) / 500f),
                    radius = (18 + (r + c + h) % 14).dp.toPx(),
                    center = Offset(cx, cy)
                )
            }
        }
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(size.width * 0.72f, size.height * 0.28f),
                radius = size.maxDimension * 0.45f
            )
        )
    }
}

@Composable
fun DecorativeMiniMapInterior(
    modifier: Modifier,
    tintUserArea: Offset = Offset(0.5f, 0.52f),
    showPins: Boolean = true,
    parchmentWashAlpha: Float = 0f
) {
    val isDark = isHomeDarkTheme()
    val baseFill = if (isDark) HomeDiscoverColors.cardDark.copy(alpha = 0.92f)
    else HomeDiscoverColors.cardWarm.copy(alpha = 0.88f)
    val line = HomeDiscoverColors.mutedGreen.copy(alpha = if (isDark) 0.18f else 0.14f)
    val block = HomeDiscoverColors.sage.copy(alpha = if (isDark) 0.12f else 0.08f)
    val pinBronze = HomeDiscoverColors.bronze.copy(alpha = 0.92f)
    val pinStem = HomeDiscoverColors.sage.copy(alpha = 0.55f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cornerRad = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        drawRoundRect(color = baseFill, cornerRadius = cornerRad)

        repeat(18) { i ->
            val y = (i + 1) * h / 19f
            drawLine(line, Offset(0f, y), Offset(w * 1f, y), strokeWidth = 0.85.dp.toPx())
        }
        repeat(14) { j ->
            val x = (j + 1) * w / 15f
            drawLine(line, Offset(x, 0f), Offset(x, h), strokeWidth = 0.45.dp.toPx())
        }

        val routeA = Path().apply {
            moveTo(w * 0.12f, h * 0.55f)
            cubicTo(w * 0.25f, h * 0.35f, w * 0.45f, h * 0.78f, w * 0.62f, h * 0.42f)
            cubicTo(w * 0.72f, h * 0.28f, w * 0.85f, h * 0.48f, w * 0.92f, h * 0.38f)
        }
        drawPath(routeA, color = pinStem, style = Stroke(2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
        val routeB = Path().apply {
            moveTo(w * 0.2f, h * 0.78f)
            cubicTo(w * 0.5f, h * 0.62f, w * 0.55f, h * 0.88f, w * 0.82f, h * 0.72f)
        }
        drawPath(routeB, color = block, style = Stroke(1.2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))

        fun drawPin(at: Offset) {
            val cx = at.x * w
            val cy = at.y * h
            drawCircle(color = pinStem, radius = 3.dp.toPx(), center = Offset(cx, cy + 5.dp.toPx()))
            drawCircle(color = pinBronze, radius = 5.dp.toPx(), center = Offset(cx, cy))
            drawCircle(
                color = Color.White.copy(alpha = 0.35f),
                radius = 2.dp.toPx(),
                center = Offset(cx - 1.2f.dp.toPx(), cy - 1.3f.dp.toPx())
            )
        }
        if (showPins) {
            drawPin(Offset(0.28f, 0.35f))
            drawPin(Offset(0.68f, 0.58f))
            drawPin(Offset(0.52f, 0.4f))
        }

        val u = Offset(tintUserArea.x * w, tintUserArea.y * h)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(HomeDiscoverColors.sage.copy(alpha = 0.35f), Color.Transparent),
                center = u,
                radius = 42.dp.toPx()
            ),
            radius = 42.dp.toPx(),
            center = u
        )
        drawCircle(color = HomeDiscoverColors.sage, radius = 6.dp.toPx(), center = u)
        drawCircle(
            color = Color.White,
            radius = 2.2.dp.toPx(),
            center = Offset(u.x - 1.2f.dp.toPx(), u.y - 1.2f.dp.toPx())
        )

        if (parchmentWashAlpha > 0f) {
            drawRoundRect(
                color = HomeDiscoverColors.parchmentAlt.copy(alpha = parchmentWashAlpha),
                cornerRadius = cornerRad
            )
        }
    }
}
