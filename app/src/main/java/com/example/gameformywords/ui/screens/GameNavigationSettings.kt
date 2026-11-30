package com.example.gameformywords.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gameformywords.R
import com.example.gameformywords.data.models.GameOrderItem
import com.example.gameformywords.ui.theme.*
import com.example.gameformywords.ui.viewmodels.GameNavigationViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameNavigationSettingsSheet(
    viewModel: GameNavigationViewModel,
    onDismiss: () -> Unit,
    onStartPlaying: (String) -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    // Using skipPartiallyExpanded to allow the sheet to fill the screen better
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Expand the sheet when custom order is enabled to show all options
    LaunchedEffect(settings.customOrderEnabled) {
        if (settings.customOrderEnabled) {
            sheetState.expand()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        modifier = Modifier.then(
            if (settings.customOrderEnabled) Modifier.fillMaxHeight() else Modifier
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (settings.customOrderEnabled) Modifier.fillMaxHeight() else Modifier.wrapContentHeight()
                )
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .background(BrandPurpleSoft.copy(alpha = 0.3f), CircleShape)
                        .size(32.dp)
                ) {
                    Text("✕", color = BrandPurple, fontWeight = FontWeight.Bold)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "الإعدادات",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black,
                            color = BrandPurple
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        painter = painterResource(id = R.drawable.game),
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                        tint = BrandPurple
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Mode Title Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "وضع التنقل بين الألعاب",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black)
                    )
                    Text(
                        text = "اختر الطريقة التي ترغب بها في التنقل بين الألعاب بعد الفوز.",
                        style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray),
                        textAlign = TextAlign.End
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(BrandPurpleSoft.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_matching),
                        contentDescription = null,
                        tint = BrandPurple,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Option 1: Auto Cycle
            AutoCycleOption(
                enabled = settings.autoCycleEnabled,
                onToggle = { viewModel.toggleAutoCycle(it) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Option 2: Custom Order
            CustomOrderOption(
                enabled = settings.customOrderEnabled,
                onToggle = { viewModel.toggleCustomOrder(it) },
                gameOrder = settings.gameOrder,
                onGameEnabledToggle = { id, enabled -> viewModel.toggleGameEnabled(id, enabled) },
                onOrderUpdate = { viewModel.updateGameOrder(it) },
                onStartPlaying = {
                    val firstGame = settings.gameOrder.firstOrNull { it.enabled }
                    if (firstGame != null) {
                        onStartPlaying(firstGame.gameId)
                        onDismiss()
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Footer Note
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = BrandYellow.copy(alpha = 0.1f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "سيتم الانتقال دائماً إلى آخر مرحلة مفتوحة في اللعبة التالية في الترتيب.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.Gray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Icon(
                        painter = painterResource(id = R.drawable.ic_definition),
                        contentDescription = null,
                        tint = BrandYellow,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AutoCycleOption(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, if (enabled) BrandPurpleSoft else Color.LightGray.copy(alpha = 0.3f)),
        color = if (enabled) BrandPurpleSoft.copy(alpha = 0.1f) else Color.White
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "التنقل التلقائي بين جميع الألعاب",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (enabled) BrandPurple else Color.Black
                        ),
                        textAlign = TextAlign.End
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .background(if (enabled) BrandPurple else Color.Gray, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("↺", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = BrandPurple
                    )
                )
            }
            Text(
                text = "عند الفوز في أي لعبة، ستنتقل تلقائياً إلى آخر مرحلة مفتوحة في لعبة أخرى.",
                style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray, fontSize = 10.sp),
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            )

            AnimatedVisibility(visible = enabled) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = BrandPurpleSoft.copy(alpha = 0.2f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "سيتم تخطي الألعاب المكتملة بالكامل.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = BrandPurple,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            textAlign = TextAlign.End,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .background(BrandPurple, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("i", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomOrderOption(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    gameOrder: List<GameOrderItem>,
    onGameEnabledToggle: (String, Boolean) -> Unit,
    onOrderUpdate: (List<GameOrderItem>) -> Unit,
    onStartPlaying: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, if (enabled) BrandPurpleSoft else Color.LightGray.copy(alpha = 0.3f)),
        color = Color.White
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "تخصيص التنقل بين الألعاب",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (enabled) BrandPurple else Color.Black
                        ),
                        textAlign = TextAlign.End
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = BrandPurple
                    )
                )
            }
            Text(
                text = "حدد الألعاب والترتيب الذي ترغب في الانتقال به بعد الفوز.",
                style = MaterialTheme.typography.bodySmall.copy(color = Color.Gray, fontSize = 10.sp),
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(visible = enabled) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    Text(
                        text = "ترتيب الانتقال",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = Color.Gray),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    ReorderableGameList(
                        items = gameOrder,
                        onOrderUpdate = onOrderUpdate,
                        onGameEnabledToggle = onGameEnabledToggle
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = onStartPlaying,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPurple)
                    ) {
                        Text("▶", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "بدء اللعب", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun ReorderableGameList(
    items: List<GameOrderItem>,
    onOrderUpdate: (List<GameOrderItem>) -> Unit,
    onGameEnabledToggle: (String, Boolean) -> Unit
) {
    val itemsState = remember(items) { mutableStateListOf(*items.toTypedArray()) }
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }

    LaunchedEffect(items) {
        if (items.map { it.gameId } != itemsState.map { it.gameId }) {
            itemsState.clear()
            itemsState.addAll(items)
        }
    }
    
    Column(modifier = Modifier.fillMaxWidth()) {
        itemsState.forEachIndexed { index, item ->
            val isDragging = draggingIndex == index
            
            GameOrderListItem(
                item = item,
                modifier = Modifier
                    .offset { IntOffset(0, if (isDragging) dragOffset.roundToInt() else 0) }
                    .zIndex(if (isDragging) 1f else 0f)
                    .graphicsLayer {
                        val scale = if (isDragging) 1.04f else 1f
                        scaleX = scale
                        scaleY = scale
                        if (isDragging) {
                            shadowElevation = 8.dp.toPx()
                            shape = RoundedCornerShape(12.dp)
                            clip = true
                        }
                    }
                    .background(if (isDragging) Color.White else Color.Transparent, RoundedCornerShape(12.dp)),
                onDragStart = { draggingIndex = index },
                onDragEnd = {
                    draggingIndex = null
                    dragOffset = 0f
                    onOrderUpdate(itemsState.toList())
                },
                onDrag = { delta ->
                    dragOffset += delta
                    val threshold = 140f // Approximate height of item + padding
                    
                    var currentIdx = draggingIndex ?: return@GameOrderListItem
                    
                    // Move down
                    while (dragOffset > threshold && currentIdx < itemsState.size - 1) {
                        val movedItem = itemsState.removeAt(currentIdx)
                        itemsState.add(currentIdx + 1, movedItem)
                        currentIdx++
                        draggingIndex = currentIdx
                        dragOffset -= threshold
                    }
                    
                    // Move up
                    while (dragOffset < -threshold && currentIdx > 0) {
                        val movedItem = itemsState.removeAt(currentIdx)
                        itemsState.add(currentIdx - 1, movedItem)
                        currentIdx--
                        draggingIndex = currentIdx
                        dragOffset += threshold
                    }
                },
                onEnabledToggle = { onGameEnabledToggle(item.gameId, it) }
            )
            if (index < itemsState.size - 1 && !isDragging && draggingIndex != index + 1) {
                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.2f))
            }
        }
    }
}

@Composable
fun GameOrderListItem(
    item: GameOrderItem,
    modifier: Modifier = Modifier,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onDrag: (Float) -> Unit,
    onEnabledToggle: (Boolean) -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        // Drag Handle
        Box(
            modifier = Modifier
                .padding(8.dp)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { onDragStart() },
                        onDragEnd = { onDragEnd() },
                        onDragCancel = { onDragEnd() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDrag(dragAmount.y)
                        }
                    )
                }
        ) {
            MenuIcon(color = Color.LightGray, modifier = Modifier.size(18.dp))
        }
        
        Spacer(modifier = Modifier.weight(1f))
        
        Text(text = item.title, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        
        Spacer(modifier = Modifier.width(8.dp))
        
        Icon(
            painter = painterResource(id = item.iconRes),
            contentDescription = null,
            tint = BrandPurple,
            modifier = Modifier.size(18.dp)
        )
        
        Spacer(modifier = Modifier.width(12.dp))
        
        Box(
            modifier = Modifier
                .size(20.dp)
                .background(Color(0xFFF8F8FF), RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = item.order.toString(), fontSize = 10.sp, color = Color.Gray)
        }
        
        Spacer(modifier = Modifier.width(12.dp))
        
        Checkbox(
            checked = item.enabled,
            onCheckedChange = onEnabledToggle,
            modifier = Modifier.size(20.dp),
            colors = CheckboxDefaults.colors(checkedColor = BrandPurple)
        )
    }
}
