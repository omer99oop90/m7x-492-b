package com.example.gameformywords.ui.screens

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.gameformywords.R
import com.example.gameformywords.ui.theme.*
import com.example.gameformywords.ui.utils.AdManager
import com.example.gameformywords.ui.utils.LevelStorageHelper
import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val CardColors = listOf(
    Color(0xFF00BFA5) to Color(0xFFE0F2F1), // Teal
    Color(0xFFFFB300) to Color(0xFFFFF8E1), // Amber/Orange
    BrandPurple to BrandPurpleSoft,
    Color(0xFFE91E63) to Color(0xFFFCE4EC), // Pink
    Color(0xFF2196F3) to Color(0xFFE3F2FD), // Blue
    Color(0xFF9C27B0) to Color(0xFFF3E5F5)  // Purple
)

data class WordData(val data: Map<String, String>)
data class WordList(
    val name: String,
    val words: List<WordData>,
    val progress: Float = 0f,
    val isFavorite: Boolean = false,
    val englishKey: String = "en",
    val arabicKey: String = "ar",
    val definitionKey: String = "definition",
    val category: String = "أخرى",
    val colorIndex: Int = 0,
    val iconIndex: Int = 0,
    val lastAccess: Long = System.currentTimeMillis()
)

private fun getInitialStudyWords(): List<WordData> {
    return listOf(
        mapOf("en" to "Hello", "ar" to "مرحباً", "definition" to "A common greeting used to say hi."),
        mapOf("en" to "Book", "ar" to "كتاب", "definition" to "A set of printed pages, bound together."),
        mapOf("en" to "School", "ar" to "مدرسة", "definition" to "An institution for educating children."),
        mapOf("en" to "Apple", "ar" to "تفاحة", "definition" to "A round fruit with red, green, or yellow skin."),
        mapOf("en" to "Water", "ar" to "ماء", "definition" to "A colorless, transparent, odorless liquid."),
        mapOf("en" to "Teacher", "ar" to "معلم", "definition" to "A person who teaches, especially in a school."),
        mapOf("en" to "Friend", "ar" to "صديق", "definition" to "A person whom one knows and with whom one has a bond of mutual affection."),
        mapOf("en" to "House", "ar" to "منزل", "definition" to "A building in which people live."),
        mapOf("en" to "Car", "ar" to "سيارة", "definition" to "A road vehicle, typically with four wheels."),
        mapOf("en" to "Work", "ar" to "عمل", "definition" to "Activity involving mental or physical effort done in order to achieve a purpose."),
        mapOf("en" to "Happy", "ar" to "سعيد", "definition" to "Feeling or showing pleasure or contentment."),
        mapOf("en" to "Sad", "ar" to "حزين", "definition" to "Feeling or showing sorrow; unhappy."),
        mapOf("en" to "Big", "ar" to "كبير", "definition" to "Of considerable size, extent, or intensity."),
        mapOf("en" to "Small", "ar" to "صغير", "definition" to "Of a size that is less than normal or usual."),
        mapOf("en" to "Good", "ar" to "جيد", "definition" to "To be desired or approved of."),
        mapOf("en" to "Bad", "ar" to "سيئ", "definition" to "Of poor quality or low standard."),
        mapOf("en" to "Bread", "ar" to "خبز", "definition" to "Food made of flour, water, and yeast mixed together and baked."),
        mapOf("en" to "Milk", "ar" to "حليب", "definition" to "An opaque white fluid rich in fat and protein, secreted by female mammals."),
        mapOf("en" to "Sun", "ar" to "شمس", "definition" to "The star around which the earth orbits."),
        mapOf("en" to "Moon", "ar" to "قمر", "definition" to "The natural satellite of the earth."),
        mapOf("en" to "Tree", "ar" to "شجرة", "definition" to "A woody perennial plant, typically having a single stem or trunk."),
        mapOf("en" to "Flower", "ar" to "زهرة", "definition" to "The seed-bearing part of a plant, often colorful and fragrant."),
        mapOf("en" to "Day", "ar" to "يوم", "definition" to "A period of twenty-four hours."),
        mapOf("en" to "Night", "ar" to "ليل", "definition" to "The period from sunset to sunrise in each twenty-four hours."),
        mapOf("en" to "Boy", "ar" to "ولد", "definition" to "A male child or young man."),
        mapOf("en" to "Girl", "ar" to "بنت", "definition" to "A female child or young woman."),
        mapOf("en" to "Family", "ar" to "عائلة", "definition" to "A group of one or more parents and their children living together as a unit."),
        mapOf("en" to "Road", "ar" to "طريق", "definition" to "A wide way leading from one place to another, especially one with a prepared surface."),
        mapOf("en" to "City", "ar" to "مدينة", "definition" to "A large town."),
        mapOf("en" to "Village", "ar" to "قرية", "definition" to "A group of houses and associated buildings, larger than a hamlet and smaller than a town."),
        mapOf("en" to "Country", "ar" to "بلد", "definition" to "A nation with its own government."),
        mapOf("en" to "Ocean", "ar" to "محيط", "definition" to "A very large expanse of sea."),
        mapOf("en" to "River", "ar" to "نهر", "definition" to "A large natural stream of water flowing in a channel to the sea."),
        mapOf("en" to "Mountain", "ar" to "جبل", "definition" to "A large natural elevation of the earth's surface."),
        mapOf("en" to "Time", "ar" to "وقت", "definition" to "The indefinite continued progress of existence and events."),
        mapOf("en" to "Year", "ar" to "سنة", "definition" to "The time taken by the earth to make one revolution around the sun."),
        mapOf("en" to "Life", "ar" to "حياة", "definition" to "The condition that distinguishes animals and plants from inorganic matter."),
        mapOf("en" to "Love", "ar" to "حب", "definition" to "An intense feeling of deep affection."),
        mapOf("en" to "Power", "ar" to "قوة", "definition" to "The ability to do something or act in a particular way."),
        mapOf("en" to "Music", "ar" to "موسيقى", "definition" to "Vocal or instrumental sounds combined in such a way as to produce beauty of form."),
        mapOf("en" to "Movie", "ar" to "فيلم", "definition" to "A story or event recorded by a camera as a set of moving images."),
        mapOf("en" to "Computer", "ar" to "كمبيوتر", "definition" to "An electronic device for storing and processing data."),
        mapOf("en" to "Phone", "ar" to "هاتف", "definition" to "A system for transmitting voices over a distance using wire or radio."),
        mapOf("en" to "Table", "ar" to "طاولة", "definition" to "A piece of furniture with a flat top and one or more legs."),
        mapOf("en" to "Chair", "ar" to "كرسي", "definition" to "A separate seat for one person, typically with a back and four legs."),
        mapOf("en" to "Window", "ar" to "نافذة", "definition" to "An opening in a wall or door that is fitted with glass."),
        mapOf("en" to "Door", "ar" to "باب", "definition" to "A hinged, sliding, or revolving barrier at the entrance to a building."),
        mapOf("en" to "Pen", "ar" to "قلم", "definition" to "An instrument for writing or drawing with ink."),
        mapOf("en" to "Paper", "ar" to "ورقة", "definition" to "Material manufactured in thin sheets from the pulp of wood or other fibrous substances."),
        mapOf("en" to "Shirt", "ar" to "قميص", "definition" to "A garment for the upper body made of cotton or a similar fabric.")
    ).map { WordData(it) }
}

@Composable
fun ListsScreen(
    onListSelected: (String) -> Unit,
    onStatsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val listsFile = remember { File(context.filesDir, "user_lists.json") }
    val categoriesFile = remember { File(context.filesDir, "categories.json") }
    
    var showAddDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf<WordList?>(null) }
    var showResetConfirmDialog by remember { mutableStateOf<WordList?>(null) }
    var showEditDialog by remember { mutableStateOf<WordList?>(null) }
    var showAddTabDialog by remember { mutableStateOf(false) }
    var tabToManage by remember { mutableStateOf<String?>(null) }
    
    val wordLists = remember { mutableStateListOf<WordList>() }
    val userCategories = remember { mutableStateListOf<String>() }

    fun saveLists() {
        try {
            val jsonArray = JSONArray()
            wordLists.forEach { list ->
                val listObj = JSONObject()
                listObj.put("name", list.name)
                listObj.put("progress", list.progress.toDouble())
                listObj.put("isFavorite", list.isFavorite)
                listObj.put("englishKey", list.englishKey)
                listObj.put("arabicKey", list.arabicKey)
                listObj.put("definitionKey", list.definitionKey)
                listObj.put("category", list.category)
                listObj.put("colorIndex", list.colorIndex)
                listObj.put("iconIndex", list.iconIndex)
                listObj.put("lastAccess", list.lastAccess)
                val wordsArray = JSONArray()
                list.words.forEach { word ->
                    val wordObj = JSONObject()
                    word.data.forEach { (key, value) ->
                        wordObj.put(key, value)
                    }
                    wordsArray.put(wordObj)
                }
                listObj.put("words", wordsArray)
                jsonArray.put(listObj)
            }
            listsFile.writeText(jsonArray.toString())
        } catch (_: Exception) {}
    }

    fun saveCategories() {
        try {
            val jsonArray = JSONArray()
            userCategories.forEach { jsonArray.put(it) }
            categoriesFile.writeText(jsonArray.toString())
        } catch (_: Exception) {}
    }

    fun deleteCategory(name: String) {
        if (userCategories.remove(name)) {
            saveCategories()
            wordLists.forEachIndexed { i, list ->
                if (list.category == name) {
                    wordLists[i] = list.copy(category = "أخرى")
                }
            }
            saveLists()
        }
    }

    fun renameCategory(oldName: String, newName: String) {
        val idx = userCategories.indexOf(oldName)
        if (idx != -1) {
            userCategories[idx] = newName
            saveCategories()
            wordLists.forEachIndexed { i, list ->
                if (list.category == oldName) {
                    wordLists[i] = list.copy(category = newName)
                }
            }
            saveLists()
        }
    }

    LaunchedEffect(Unit) {
        if (categoriesFile.exists()) {
            try {
                val jsonArray = JSONArray(categoriesFile.readText())
                userCategories.clear()
                for (i in 0 until jsonArray.length()) {
                    userCategories.add(jsonArray.getString(i))
                }
            } catch (_: Exception) {}
        }

        if (listsFile.exists()) {
            wordLists.clear()
            try {
                val jsonStr = listsFile.readText()
                val jsonArray = JSONArray(jsonStr)
                for (i in 0 until jsonArray.length()) {
                    val listObj = jsonArray.getJSONObject(i)
                    val name = listObj.getString("name")
                    val progress = listObj.optDouble("progress", 0.0).toFloat()
                    val isFav = listObj.optBoolean("isFavorite", false)
                    val enKey = listObj.optString("englishKey", "en")
                    val arKey = listObj.optString("arabicKey", "ar")
                    val defKey = listObj.optString("definitionKey", "definition")
                    val cat = listObj.optString("category", "أخرى")
                    val cIdx = listObj.optInt("colorIndex", 0)
                    val iIdx = listObj.optInt("iconIndex", 0)
                    val lastAcc = listObj.optLong("lastAccess", System.currentTimeMillis())
                    val wordsArray = listObj.getJSONArray("words")
                    val words = mutableListOf<WordData>()
                    for (j in 0 until wordsArray.length()) {
                        val wordObj = wordsArray.getJSONObject(j)
                        val wordMap = mutableMapOf<String, String>()
                        wordObj.keys().forEach { key ->
                            wordMap[key] = wordObj.getString(key)
                        }
                        words.add(WordData(wordMap))
                    }
                    wordLists.add(WordList(name, words, progress, isFav, enKey, arKey, defKey, cat, cIdx, iIdx, lastAcc))
                }
            } catch (_: Exception) {}
        }
        
        if (wordLists.isEmpty()) {
            val studyWords = getInitialStudyWords()
            wordLists.add(WordList(context.getString(R.string.study_words).trim(), studyWords, 0f))
            saveLists()
        } else {
            // التأكد من أن قائمة الدراسة ليست فارغة إذا كانت موجودة
            val studyListName = context.getString(R.string.study_words).trim()
            val studyListIndex = wordLists.indexOfFirst { it.name.trim() == studyListName }
            if (studyListIndex != -1 && wordLists[studyListIndex].words.isEmpty()) {
                wordLists[studyListIndex] = wordLists[studyListIndex].copy(words = getInitialStudyWords())
                saveLists()
            }
        }
    }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchVisible by remember { mutableStateOf(false) }
    
    val categories = remember {
        derivedStateOf {
            listOf(
                context.getString(R.string.tab_all),
                context.getString(R.string.tab_favorites)
            ) + userCategories + listOf("أخرى")
        }
    }

    val filteredLists = remember {
        derivedStateOf {
            wordLists.filter { list ->
                val matchesTab = when (selectedTabIndex) {
                    0 -> true
                    1 -> list.isFavorite
                    else -> list.category == categories.value.getOrElse(selectedTabIndex) { "" }
                }
                val matchesSearch = list.name.contains(searchQuery, ignoreCase = true)
                matchesTab && matchesSearch
            }
        }
    }

    Scaffold(
        bottomBar = {
            BottomNavigationBar(
                onListsClick = {},
                onStatsClick = onStatsClick,
                onProfileClick = onProfileClick,
                selectedIndex = 0
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            ListsHeader(
                onAddClicked = { showAddDialog = true },
                onSearchClicked = { isSearchVisible = !isSearchVisible },
                isSearchActive = isSearchVisible
            )
            
            AnimatedVisibility(visible = isSearchVisible) {
                ListsSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    onClearQuery = { searchQuery = "" },
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
            
                CategoryTabs(
                    selectedTabIndex = selectedTabIndex,
                    categories = categories.value,
                    onTabSelected = { selectedTabIndex = it }
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    itemsIndexed(filteredLists.value) { _, list ->
                    WordListCard(
                        modifier = Modifier.animateContentSize(),
                        list = list,
                        onClick = { onListSelected(list.name) },
                        onAction = { action ->
                            when (action) {
                                ListAction.Delete -> showDeleteConfirmDialog = list
                                ListAction.Favorite -> {
                                    val idx = wordLists.indexOf(list)
                                    if (idx != -1) {
                                        wordLists[idx] = list.copy(isFavorite = !list.isFavorite)
                                        saveLists()
                                    }
                                }
                                ListAction.Reset -> showResetConfirmDialog = list
                                ListAction.EditName -> showEditDialog = list
                            }
                        }
                    )
                }
            }
        }
    }

    if (showAddTabDialog) {
        AddTabDialog(
            onDismiss = { showAddTabDialog = false },
            onSave = { newTab ->
                if (newTab.isNotBlank() && newTab !in categories.value) {
                    userCategories.add(newTab)
                    saveCategories()
                }
                showAddTabDialog = false
            }
        )
    }

    tabToManage?.let { tab ->
        ManageTabDialog(
            tabName = tab,
            onDismiss = { tabToManage = null },
            onRename = { newName ->
                renameCategory(tab, newName)
                tabToManage = null
            },
            onDelete = {
                deleteCategory(tab)
                tabToManage = null
            }
        )
    }

    if (showAddDialog) {
        AddListDialog(
            onDismiss = { showAddDialog = false },
            categories = categories.value,
            onAddCategory = { newCat ->
                if (newCat.isNotBlank() && newCat !in userCategories) {
                    userCategories.add(newCat)
                    saveCategories()
                }
            },
            onDeleteCategory = { cat ->
                deleteCategory(cat)
            }
        ) { newList ->
            wordLists.add(newList)
            saveLists()
            showAddDialog = false
            AdManager.findActivity(context)?.let { activity ->
                AdManager.showInterstitial(activity)
            }
        }
    }

    showDeleteConfirmDialog?.let { list ->
        DeleteConfirmationDialog(
            onDismiss = { showDeleteConfirmDialog = null },
            onConfirm = {
                LevelStorageHelper.deleteListData(context, list.name)
                
                wordLists.remove(list)
                saveLists()
                showDeleteConfirmDialog = null
            }
        )
    }

    showResetConfirmDialog?.let { list ->
        ResetConfirmationDialog(
            onDismiss = { showResetConfirmDialog = null },
            onConfirm = {
                LevelStorageHelper.resetListProgress(context, list.name)
                
                val idx = wordLists.indexOf(list)
                if (idx != -1) {
                    wordLists[idx] = list.copy(progress = 0f)
                    saveLists()
                }
                showResetConfirmDialog = null
            }
        )
    }

    if (showEditDialog != null) {
        val list = showEditDialog!!
        EditListDialog(
            list = list,
            onDismiss = { showEditDialog = null },
            categories = categories.value,
            onAddCategory = { newCat ->
                if (newCat.isNotBlank() && newCat !in userCategories) {
                    userCategories.add(newCat)
                    saveCategories()
                }
            },
            onDeleteCategory = { cat ->
                deleteCategory(cat)
            },
            onSave = { updatedList ->
                if (updatedList.name != list.name) {
                    LevelStorageHelper.renameListData(context, list.name, updatedList.name)
                }

                val idx = wordLists.indexOf(list)
                if (idx != -1) {
                    wordLists[idx] = updatedList
                    saveLists()
                }
                showEditDialog = null
            }
        )
    }
}

@Composable
fun AddTabDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var tabName by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Text(
                    text = "إضافة تبويب جديد",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IOSLikeTextField(
                    value = tabName,
                    onValueChange = { tabName = it },
                    placeholder = "مثلاً: عمل، دراسة..."
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("إلغاء", color = Color.Gray)
                    }
                    Button(
                        onClick = { if (tabName.isNotBlank()) onSave(tabName) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPurple),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("حفظ")
                    }
                }
            }
        }
    }
}

@Composable
fun EditJsonDialog(
    list: WordList,
    onDismiss: () -> Unit,
    onSave: (WordList) -> Unit
) {
    var englishKey by remember { mutableStateOf(list.englishKey) }
    var arabicKey by remember { mutableStateOf(list.arabicKey) }
    var definitionKey by remember { mutableStateOf(list.definitionKey) }
    
    val initialJson = remember(list) {
        try {
            val arr = JSONArray()
            list.words.forEach { word ->
                val obj = JSONObject()
                word.data.forEach { (k, v) -> obj.put(k, v) }
                arr.put(obj)
            }
            arr.toString(4)
        } catch (_: Exception) { "" }
    }
    
    var jsonText by remember { mutableStateOf(initialJson) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "تعديل كود JSON",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Text(
                        text = "إلغاء",
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .clickable { onDismiss() },
                        color = BrandPurple,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                "مفاتيح البيانات (Keys)", 
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IOSLikeTextField(
                                    value = englishKey,
                                    onValueChange = { englishKey = it },
                                    label = "English Key",
                                    modifier = Modifier.weight(1f),
                                    placeholder = "en"
                                )
                                IOSLikeTextField(
                                    value = arabicKey,
                                    onValueChange = { arabicKey = it },
                                    label = "Arabic Key",
                                    modifier = Modifier.weight(1f),
                                    placeholder = "ar"
                                )
                            }
                            IOSLikeTextField(
                                value = definitionKey,
                                onValueChange = { definitionKey = it },
                                label = "Definition Key",
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = "definition"
                            )
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                "محتوى الكلمات (JSON Array)", 
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            IOSLikeTextField(
                                value = jsonText,
                                onValueChange = { jsonText = it; errorMessage = null },
                                placeholder = "[{\"en\": \"word\", \"ar\": \"كلمة\"}]",
                                singleLine = false,
                                minHeight = 400.dp
                            )
                        }
                    }

                    if (errorMessage != null) {
                        item {
                            Text(errorMessage!!, color = Color.Red, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                Box(modifier = Modifier.padding(20.dp)) {
                    Button(
                        onClick = {
                            try {
                                val words = mutableListOf<WordData>()
                                val jsonArray = JSONArray(jsonText)
                                for (i in 0 until jsonArray.length()) {
                                    val obj = jsonArray.getJSONObject(i)
                                    val wordMap = mutableMapOf<String, String>()
                                    obj.keys().forEach { wordMap[it] = obj.getString(it) }
                                    words.add(WordData(wordMap))
                                }
                                
                                onSave(list.copy(
                                    words = words,
                                    englishKey = englishKey.ifBlank { "en" },
                                    arabicKey = arabicKey.ifBlank { "ar" },
                                    definitionKey = definitionKey.ifBlank { "definition" }
                                ))
                            } catch (e: Exception) {
                                errorMessage = "كود JSON غير صالح: ${e.message}"
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandPurple),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("حفظ التعديلات", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
fun ManageTabDialog(
    tabName: String,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit
) {
    var isRenaming by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf(tabName) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Text(
                    text = if (isRenaming) "إعادة تسمية التبويب" else "إدارة التبويب: $tabName",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isRenaming) {
                    IOSLikeTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        placeholder = "الاسم الجديد"
                    )
                } else {
                    Button(
                        onClick = { isRenaming = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(12.dp),
                        elevation = null
                    ) {
                        Icon(Icons.Default.Edit, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إعادة تسمية", color = MaterialTheme.colorScheme.primary)
                    }
                    Button(
                        onClick = onDelete,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE5E5).copy(alpha = if (isSystemInDarkTheme()) 0.2f else 1.0f)),
                        shape = RoundedCornerShape(12.dp),
                        elevation = null
                    ) {
                        Icon(Icons.Default.Delete, null, tint = Color(0xFFD32F2F))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("حذف التبويب", color = Color(0xFFD32F2F))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("إلغاء", color = Color.Gray)
                    }
                    if (isRenaming) {
                        Button(
                            onClick = { if (newName.isNotBlank() && newName != tabName) onRename(newName) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandPurple),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("حفظ")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditListDialog(
    list: WordList,
    onDismiss: () -> Unit,
    categories: List<String>,
    onAddCategory: (String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSave: (WordList) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        EditListDialogContent(list, onDismiss, categories, onAddCategory, onDeleteCategory, onSave)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditListDialogContent(
    list: WordList,
    onDismiss: () -> Unit,
    categories: List<String>,
    onAddCategory: (String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSave: (WordList) -> Unit
) {
    var listName by remember { mutableStateOf(list.name) }
    var selectedColorIndex by remember { mutableIntStateOf(list.colorIndex) }
    var selectedIconIndex by remember { mutableIntStateOf(list.iconIndex) }
    var englishKey by remember { mutableStateOf(list.englishKey) }
    var arabicKey by remember { mutableStateOf(list.arabicKey) }
    var definitionKey by remember { mutableStateOf(list.definitionKey) }
    var category by remember { mutableStateOf(list.category) }
    var showJsonEditor by remember { mutableStateOf(false) }
    var showAddCategoryLocal by remember { mutableStateOf(false) }
    
    val context = LocalContext.current
    val systemTabs = listOf(context.getString(R.string.tab_all), context.getString(R.string.tab_favorites), "أخرى")

    if (showAddCategoryLocal) {
        AddTabDialog(
            onDismiss = { showAddCategoryLocal = false },
            onSave = { newCat ->
                onAddCategory(newCat)
                category = newCat
                showAddCategoryLocal = false
            }
        )
    }

    if (showJsonEditor) {
        EditJsonDialog(
            list = list,
            onDismiss = { showJsonEditor = false },
            onSave = { updatedList ->
                onSave(updatedList)
                showJsonEditor = false
                onDismiss() 
            }
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.edit_list_name_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                Text(
                    text = stringResource(R.string.cancel_button),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clickable { onDismiss() },
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    IOSLikeTextField(
                        value = listName,
                        onValueChange = { listName = it },
                        label = stringResource(R.string.list_name_label),
                        placeholder = "اسم القائمة"
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "التصنيف (التبويب)",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        )
                        
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categories.forEach { cat ->
                                if (cat != context.getString(R.string.tab_all) && cat != context.getString(R.string.tab_favorites)) {
                                    Surface(
                                        onClick = { category = cat },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (category == cat) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant,
                                        border = if (category == cat) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = cat,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (category == cat) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (cat !in systemTabs) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete",
                                                    tint = Color.Red.copy(alpha = 0.6f),
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clickable { 
                                                            onDeleteCategory(cat)
                                                            if (category == cat) category = "أخرى"
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            
                            Surface(
                                onClick = { showAddCategoryLocal = true },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = "جديد",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "تعديل البيانات المتقدم",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        )
                        Button(
                            onClick = { showJsonEditor = true },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(12.dp),
                            elevation = null
                        ) {
                            ListsCodeIcon(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تعديل كود JSON", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = stringResource(R.string.select_list_color),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CardColors.forEachIndexed { index, (primary, _) ->
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(primary)
                                        .border(
                                            width = if (selectedColorIndex == index) 3.dp else 0.dp,
                                            color = if (selectedColorIndex == index) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f) else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedColorIndex = index }
                                )
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = stringResource(R.string.select_list_icon),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            for (i in 0 until 6) {
                                val isSelected = selectedIconIndex == i
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                                        .border(
                                            width = if (isSelected) 1.dp else 0.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.outline else Color.Transparent,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedIconIndex = i },
                                    contentAlignment = Alignment.Center
                                ) {
                                    CardIcon(
                                        index = i,
                                        color = CardColors[selectedColorIndex].first,
                                        modifier = Modifier.size(24.dp),
                                        useIconIndex = true
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Button(
                    onClick = {
                        onSave(
                            list.copy(
                                name = listName,
                                colorIndex = selectedColorIndex,
                                iconIndex = selectedIconIndex,
                                englishKey = englishKey.ifBlank { "en" },
                                arabicKey = arabicKey.ifBlank { "ar" },
                                definitionKey = definitionKey.ifBlank { "definition" },
                                category = category.ifBlank { "أخرى" }
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(16.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp)
                ) {
                    Text(
                        stringResource(R.string.save_button),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
fun AddListDialog(
    onDismiss: () -> Unit,
    initialTab: Int = 0,
    categories: List<String>,
    onAddCategory: (String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSave: (WordList) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AddListDialogContent(
            onDismiss = onDismiss,
            initialTab = initialTab,
            categories = categories,
            onAddCategory = onAddCategory,
            onDeleteCategory = onDeleteCategory,
            onSave = onSave
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddListDialogContent(
    onDismiss: () -> Unit,
    initialTab: Int = 0,
    categories: List<String>,
    onAddCategory: (String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSave: (WordList) -> Unit
) {
    var selectedAddTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) } // 0: Code, 1: File
    var listName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("أخرى") }
    var englishKey by remember { mutableStateOf("") }
    var arabicKey by remember { mutableStateOf("") }
    var definitionKey by remember { mutableStateOf("") }
    var selectedFileName by remember { mutableStateOf("") }
    var jsonFileContent by remember { mutableStateOf<String?>(null) }
    var jsonTextContent by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showAddCategoryLocal by remember { mutableStateOf(false) }
    
    val context = LocalContext.current
    val systemTabs = listOf(context.getString(R.string.tab_all), context.getString(R.string.tab_favorites), "أخرى")

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { fileUri ->
        fileUri?.let { uri ->
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    jsonFileContent = stream.bufferedReader().use { it.readText() }
                    selectedFileName = uri.path?.split("/")?.last() ?: "Selected File"
                    errorMessage = null
                }
            } catch (_: Exception) {
                errorMessage = context.getString(R.string.error_invalid_json)
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.cancel_button),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clickable { onDismiss() },
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = stringResource(R.string.add_list_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    ListsBackArrowIcon(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    IOSLikeTextField(
                        value = listName,
                        onValueChange = { listName = it },
                        label = stringResource(R.string.list_name_label),
                        placeholder = "مثلاً: كلمات السفر",
                        trailingIcon = {
                            ListsListIcon(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
                        }
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "التصنيف (التبويب)",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        )
                        
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categories.forEach { cat ->
                                if (cat != context.getString(R.string.tab_all) && cat != context.getString(R.string.tab_favorites)) {
                                    Surface(
                                        onClick = { category = cat },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (category == cat) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant,
                                        border = if (category == cat) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = cat,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (category == cat) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (cat !in systemTabs) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete",
                                                    tint = Color.Red.copy(alpha = 0.6f),
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clickable { 
                                                            onDeleteCategory(cat)
                                                            if (category == cat) category = "أخرى"
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            
                            Surface(
                                onClick = { showAddCategoryLocal = true },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = "جديد",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    IOSSegmentedControl(
                        options = listOf(
                            stringResource(R.string.tab_add_text),
                            stringResource(R.string.tab_add_file)
                        ),
                        selectedIndex = selectedAddTab,
                        onOptionSelected = { selectedAddTab = it },
                        icons = listOf(
                            { ListsCodeIcon(color = if (selectedAddTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp)) },
                            { ListsDocumentIcon(color = if (selectedAddTab == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp)) }
                        )
                    )
                }

                if (selectedAddTab == 0) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("إعدادات المفاتيح (JSON Keys)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IOSLikeTextField(
                                    value = englishKey,
                                    onValueChange = { englishKey = it },
                                    placeholder = "مثلاً: en",
                                    label = stringResource(R.string.english_key_label),
                                    modifier = Modifier.weight(1f)
                                )
                                IOSLikeTextField(
                                    value = arabicKey,
                                    onValueChange = { arabicKey = it },
                                    placeholder = "مثلاً: ar",
                                    label = stringResource(R.string.arabic_key_label),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            IOSLikeTextField(
                                value = definitionKey,
                                onValueChange = { definitionKey = it },
                                placeholder = "مثلاً: definition",
                                label = stringResource(R.string.definition_key_label),
                                modifier = Modifier.fillMaxWidth()
                            )
                            IOSLikeTextField(
                                value = jsonTextContent,
                                onValueChange = { jsonTextContent = it; errorMessage = null },
                                placeholder = stringResource(R.string.json_code_placeholder),
                                singleLine = false,
                                minHeight = 250.dp,
                                maxHeight = 400.dp
                            )
                        }
                    }
                } else {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("إعدادات المفاتيح (JSON Keys)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IOSLikeTextField(
                                    value = englishKey,
                                    onValueChange = { englishKey = it },
                                    placeholder = "مثلاً: en",
                                    label = stringResource(R.string.english_key_label),
                                    modifier = Modifier.weight(1f)
                                )
                                IOSLikeTextField(
                                    value = arabicKey,
                                    onValueChange = { arabicKey = it },
                                    placeholder = "مثلاً: ar",
                                    label = stringResource(R.string.arabic_key_label),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            IOSLikeTextField(
                                value = definitionKey,
                                onValueChange = { definitionKey = it },
                                placeholder = "مثلاً: definition",
                                label = stringResource(R.string.definition_key_label),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { launcher.launch("application/json") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(12.dp),
                                elevation = null
                            ) {
                                Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = selectedFileName.ifEmpty { stringResource(R.string.select_json_file) },
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    item {
                        Text(errorMessage!!, color = Color.Red, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // Bottom Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Button(
                    onClick = {
                        try {
                            val words = mutableListOf<WordData>()
                            
                            val activeContent = if (selectedAddTab == 1) jsonFileContent else jsonTextContent
                            if (!activeContent.isNullOrBlank()) {
                                val jsonArray = if (activeContent.trim().startsWith("{")) {
                                    val jsonObject = JSONObject(activeContent)
                                    val keys = jsonObject.keys()
                                    var foundArray: JSONArray? = null
                                    while (keys.hasNext()) {
                                        val key = keys.next()
                                        if (jsonObject.get(key) is JSONArray) {
                                            foundArray = jsonObject.getJSONArray(key)
                                            break
                                        }
                                    }
                                    foundArray ?: JSONArray()
                                } else JSONArray(activeContent)

                                for (i in 0 until jsonArray.length()) {
                                    val obj = jsonArray.getJSONObject(i)
                                    val wordMap = mutableMapOf<String, String>()
                                    obj.keys().forEach { wordMap[it] = obj.getString(it) }
                                    words.add(WordData(wordMap))
                                }
                            }

                            if (listName.isBlank()) {
                                errorMessage = "يرجى إدخال اسم القائمة"
                            } else if (words.isEmpty()) {
                                errorMessage = "القائمة فارغة"
                            } else {
                                onSave(WordList(listName, words, 0f, false, 
                                    englishKey.ifBlank { "en" }, 
                                    arabicKey.ifBlank { "ar" }, 
                                    definitionKey.ifBlank { "definition" }, 
                                    category.ifBlank { "أخرى" },
                                    0, 0, System.currentTimeMillis()))
                            }
                        } catch (_: Exception) {
                            errorMessage = context.getString(R.string.error_invalid_json)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ListsSaveIcon(color = Color.White, modifier = Modifier.size(20.dp))
                        Text(
                            "حفظ القائمة",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }

    if (showAddCategoryLocal) {
        AddTabDialog(
            onDismiss = { showAddCategoryLocal = false },
            onSave = { newCat ->
                onAddCategory(newCat)
                category = newCat
                showAddCategoryLocal = false
            }
        )
    }
}

enum class ListAction { Delete, Favorite, Reset, EditName }

@Composable
fun ListsHeader(
    onAddClicked: () -> Unit,
    modifier: Modifier = Modifier,
    onSearchClicked: () -> Unit = {},
    isSearchActive: Boolean = false
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeaderIconButton(
                iconType = "search", 
                onClick = onSearchClicked,
                isActive = isSearchActive
            )
            
            ListsLogoIcon(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
            
            HeaderIconButton(iconType = "plus", onClick = onAddClicked)
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Text(
            text = stringResource(R.string.title_lists),
            style = MaterialTheme.typography.headlineLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 28.sp,
                letterSpacing = (-0.5).sp
            ),
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.subtitle_lists),
            style = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp
            )
        )
    }
}

@Composable
fun HeaderIconButton(
    iconType: String, 
    modifier: Modifier = Modifier, 
    onClick: () -> Unit = {},
    isActive: Boolean = false
) {
    val isPlus = iconType == "plus"
    val containerColor = when {
        isPlus -> MaterialTheme.colorScheme.primary
        isActive -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        else -> MaterialTheme.colorScheme.surface
    }
    val contentColor = when {
        isPlus -> MaterialTheme.colorScheme.onPrimary
        isActive -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        shadowElevation = if (isPlus) 4.dp else if (isActive) 0.dp else 2.dp,
        modifier = modifier.size(if (isPlus) 42.dp else 48.dp),
        tonalElevation = 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            when (iconType) {
                "menu" -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(20.dp, 2.5.dp).background(contentColor, RoundedCornerShape(2.dp)))
                        Box(modifier = Modifier.size(20.dp, 2.5.dp).background(contentColor, RoundedCornerShape(2.dp)))
                        Box(modifier = Modifier.size(20.dp, 2.5.dp).background(contentColor, RoundedCornerShape(2.dp)))
                    }
                }
                "plus" -> {
                    Box(contentAlignment = Alignment.Center) {
                        Box(modifier = Modifier.size(2.2.dp, 16.dp).background(contentColor, RoundedCornerShape(2.dp)))
                        Box(modifier = Modifier.size(16.dp, 2.2.dp).background(contentColor, RoundedCornerShape(2.dp)))
                    }
                }
                "search" -> {
                    ListsSearchIcon(color = contentColor, modifier = Modifier.size(22.dp))
                }
            }
        }
    }
}

@Composable
fun ListsSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    modifier: Modifier = Modifier
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .height(52.dp)
            .shadow(4.dp, RoundedCornerShape(16.dp), spotColor = Color.Black.copy(alpha = 0.05f)),
        placeholder = {
            Text(
                text = stringResource(R.string.search_hint),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    fontSize = 15.sp
                )
            )
        },
        leadingIcon = {
            ListsSearchIcon(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = onClearQuery) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Clear",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        shape = RoundedCornerShape(16.dp),
        colors = TextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedIndicatorColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            cursorColor = MaterialTheme.colorScheme.primary
        ),
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
    )
}

@Composable
fun CategoryTabs(
    selectedTabIndex: Int,
    categories: List<String>,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScrollableTabRow(
            selectedTabIndex = selectedTabIndex,
            modifier = Modifier.weight(1f),
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.primary,
            edgePadding = 24.dp,
            divider = {},
            indicator = { tabPositions ->
                if (selectedTabIndex < tabPositions.size) {
                    val transition = updateTransition(targetState = selectedTabIndex, label = "TabIndicator")

                    val xOffset by transition.animateDp(
                        transitionSpec = {
                            spring(
                                dampingRatio = 0.75f, // ارتداد بسيط جداً
                                stiffness = Spring.StiffnessLow // سرعة الحركة متوافقة مع الـ 300ms
                            )
                        },
                        label = "IndicatorOffset"
                    ) { index -> tabPositions[index].left + (tabPositions[index].width - 40.dp) / 2 }

                    val glowIntensity by transition.animateFloat(
                        transitionSpec = {
                            if (initialState != targetState) {
                                keyframes {
                                    durationMillis = 300
                                    0.4f at 150 // يزداد التوهج في منتصف الحركة
                                    0.1f at 300
                                }
                            } else {
                                spring()
                            }
                        },
                        label = "GlowIntensity"
                    ) { 0.1f }

                    Box(
                        Modifier
                            .fillMaxWidth()
                            .wrapContentSize(Alignment.BottomStart)
                            .offset(x = xOffset, y = (-6).dp) // مسافة 6dp عن النص
                            .width(40.dp)
                            .height(4.dp)
                            .shadow(
                                elevation = (glowIntensity * 20).dp,
                                shape = CircleShape,
                                spotColor = BrandPurple
                            )
                            .background(color = BrandPurple, shape = CircleShape)
                    )
                }
            }
        ) {
            categories.forEachIndexed { index, title ->
                val isSelected = selectedTabIndex == index
                Tab(
                    selected = isSelected,
                    onClick = { onTabSelected(index) },
                    text = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 15.sp
                            ),
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                        )
                    },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
fun WordListCard(
    list: WordList,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onAction: (ListAction) -> Unit = {},
) {
    var showMenu by remember { mutableStateOf(false) }
    
    val (primaryColor, bgColor) = CardColors[list.colorIndex % CardColors.size]

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth(0.96f) // جعل المربع أصغر قليلاً في العرض
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(20.dp), // تقليل تقوس الحواف من 28 إلى 20
                spotColor = primaryColor.copy(alpha = 0.25f),
                ambientColor = Color.Transparent
            ),
        shape = RoundedCornerShape(20.dp), // مطابقة تقوس السطح مع الظل
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .padding(vertical = 10.4.dp, horizontal = 16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val iconContainerBg = if (isSystemInDarkTheme()) {
                primaryColor.copy(alpha = 0.15f)
            } else {
                bgColor
            }

            Box(
                modifier = Modifier
                    .size(53.7.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(iconContainerBg),
                contentAlignment = Alignment.Center
            ) {
                CardIcon(
                    index = list.iconIndex,
                    color = if (isSystemInDarkTheme()) primaryColor.copy(alpha = 0.9f) else primaryColor,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = list.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 17.sp,
                        letterSpacing = (-0.3).sp
                    )
                )
                
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.word_count, list.words.size),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            fontSize = 13.sp
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "•",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "آخر دخول: ${formatRelativeTime(list.lastAccess)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            fontSize = 13.sp
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = { list.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = primaryColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Menu",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    onClick = onClick,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .height(36.dp)
                        .width(72.dp),
                    shadowElevation = 2.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.play_button),
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        )
                    }
                }
                
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    modifier = Modifier.background(MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    DropdownMenuItem(
                        text = { Text(if (list.isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة") },
                        onClick = { showMenu = false; onAction(ListAction.Favorite) },
                        leadingIcon = { 
                            ListsHeartIcon(
                                color = if (list.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, 
                                modifier = Modifier.size(20.dp),
                                isFilled = list.isFavorite
                            ) 
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_edit_name)) },
                        onClick = { showMenu = false; onAction(ListAction.EditName) },
                        leadingIcon = { Icon(Icons.Default.Edit, null) }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_reset_progress)) },
                        onClick = { showMenu = false; onAction(ListAction.Reset) },
                        leadingIcon = { Icon(Icons.Default.Refresh, null) }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_delete), color = Color.Red) },
                        onClick = { showMenu = false; onAction(ListAction.Delete) },
                        leadingIcon = { Icon(Icons.Default.Delete, null, tint = Color.Red) }
                    )
                }
            }
        }
    }
}

@Composable
fun CardIcon(
    index: Int,
    color: Color,
    modifier: Modifier = Modifier,
    useIconIndex: Boolean = false
) {
    val iconIdx = if (useIconIndex) index else index % 6
    when (iconIdx) {
        0 -> ListsControllerIcon(color = color, modifier = modifier)
        1 -> ListsFlaskIcon(color = color, modifier = modifier)
        2 -> ListsTargetIcon(color = color, modifier = modifier)
        3 -> ListsMedalIcon(color = color, modifier = modifier)
        4 -> ListsDocumentIcon(color = color, modifier = modifier)
        5 -> ListsTrophyIcon(modifier = modifier)
        else -> ListsControllerIcon(color = color, modifier = modifier)
    }
}

@Composable
fun ListsLogoIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        
        val bookWidth = w * 0.45f
        val bookHeight = h * 0.65f
        
        withTransform({
            rotate(-12f, pivot = Offset(w * 0.3f, h * 0.75f))
        }) {
            drawRoundRect(
                color = color.copy(alpha = 0.4f),
                topLeft = Offset(w * 0.15f, h * 0.25f),
                size = Size(bookWidth, bookHeight),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
        }
        
        withTransform({
            rotate(8f, pivot = Offset(w * 0.65f, h * 0.75f))
        }) {
            drawRoundRect(
                color = color.copy(alpha = 0.7f),
                topLeft = Offset(w * 0.4f, h * 0.22f),
                size = Size(bookWidth, bookHeight),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
        }
        
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.32f, h * 0.28f),
            size = Size(bookWidth, bookHeight),
            cornerRadius = CornerRadius(4.dp.toPx())
        )

        drawSparkle(Offset(w * 0.12f, h * 0.35f), 4.dp.toPx(), color)
        drawSparkle(Offset(w * 0.88f, h * 0.28f), 5.dp.toPx(), color)
        drawSparkle(Offset(w * 0.25f, h * 0.8f), 3.5.dp.toPx(), color)
        drawSparkle(Offset(w * 0.85f, h * 0.65f), 4.5.dp.toPx(), color)
    }
}

fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x - radius, center.y) // fixed quadraticTo to complete sparkle
        close()
    }
    drawPath(path, color = color)
}

@Composable
fun ListsSearchIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawCircle(color = color, radius = size.width * 0.35f, center = Offset(size.width * 0.4f, size.height * 0.4f), style = Stroke(width = 2.dp.toPx()))
        drawLine(color = color, start = Offset(size.width * 0.65f, size.height * 0.65f), end = Offset(size.width * 0.9f, size.height * 0.9f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
fun ListsHeartIcon(color: Color, modifier: Modifier = Modifier, isFilled: Boolean = false) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.5f, size.height * 0.85f)
            cubicTo(size.width * 0.1f, size.height * 0.6f, size.width * 0.1f, size.height * 0.2f, size.width * 0.5f, size.height * 0.25f)
            cubicTo(size.width * 0.9f, size.height * 0.2f, size.width * 0.9f, size.height * 0.6f, size.width * 0.5f, size.height * 0.85f)
        }
        drawPath(path, color = color, style = if (isFilled) Fill else Stroke(width = 2.dp.toPx()))
    }
}

fun formatRelativeTime(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    val seconds = diff / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val days = hours / 24

    return when {
        days == 0L -> "اليوم"
        days == 1L -> "منذ يوم"
        days == 2L -> "منذ يومين"
        days < 7L -> "منذ $days أيام"
        days < 14L -> "منذ أسبوعين"
        days < 30L -> "منذ ${days / 7} أسابيع"
        else -> "منذ فترة طويلة"
    }
}

fun updateListLastAccess(context: android.content.Context, listName: String) {
    try {
        val listsFile = java.io.File(context.filesDir, "user_lists.json")
        if (listsFile.exists()) {
            val jsonArray = org.json.JSONArray(listsFile.readText())
            var found = false
            for (i in 0 until jsonArray.length()) {
                val listObj = jsonArray.getJSONObject(i)
                if (listObj.getString("name") == listName) {
                    listObj.put("lastAccess", System.currentTimeMillis())
                    found = true
                    break
                }
            }
            if (found) {
                listsFile.writeText(jsonArray.toString())
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

@Composable
fun ListsControllerIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.2f, size.height * 0.4f)
            lineTo(size.width * 0.8f, size.height * 0.4f)
            cubicTo(size.width * 0.95f, size.height * 0.4f, size.width * 0.95f, size.height * 0.8f, size.width * 0.8f, size.height * 0.8f)
            lineTo(size.width * 0.6f, size.height * 0.8f)
            lineTo(size.width * 0.5f, size.height * 0.7f)
            lineTo(size.width * 0.4f, size.height * 0.8f)
            lineTo(size.width * 0.2f, size.height * 0.8f)
            cubicTo(size.width * 0.05f, size.height * 0.8f, size.width * 0.05f, size.height * 0.4f, size.width * 0.2f, size.height * 0.4f)
        }
        drawPath(path, color = color, style = Stroke(width = 2.dp.toPx()))
        drawCircle(color = color, radius = 2.dp.toPx(), center = Offset(size.width * 0.75f, size.height * 0.55f))
        drawCircle(color = color, radius = 2.dp.toPx(), center = Offset(size.width * 0.82f, size.height * 0.62f))
    }
}

@Composable
fun ListsFlaskIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.4f, size.height * 0.2f)
            lineTo(size.width * 0.6f, size.height * 0.2f)
            lineTo(size.width * 0.6f, size.height * 0.5f)
            lineTo(size.width * 0.85f, size.height * 0.85f)
            lineTo(size.width * 0.15f, size.height * 0.85f)
            lineTo(size.width * 0.4f, size.height * 0.5f)
            close()
        }
        drawPath(path, color = color, style = Stroke(width = 2.dp.toPx()))
        val liquidPath = Path().apply {
            moveTo(size.width * 0.3f, size.height * 0.65f)
            lineTo(size.width * 0.7f, size.height * 0.65f)
            lineTo(size.width * 0.8f, size.height * 0.8f)
            lineTo(size.width * 0.2f, size.height * 0.8f)
            close()
        }
        drawPath(liquidPath, color = color.copy(alpha = 0.5f), style = Fill)
    }
}

@Composable
fun ListsTargetIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawCircle(color = color, radius = size.width * 0.4f, center = center, style = Stroke(width = 2.dp.toPx()))
        drawCircle(color = color, radius = size.width * 0.25f, center = center, style = Stroke(width = 2.dp.toPx()))
        drawCircle(color = color, radius = size.width * 0.1f, center = center, style = Fill)
    }
}

@Composable
fun ListsMedalIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawCircle(color = color, radius = size.width * 0.3f, center = Offset(size.width * 0.5f, size.height * 0.35f), style = Stroke(width = 2.dp.toPx()))
        val path = Path().apply {
            moveTo(size.width * 0.4f, size.height * 0.6f)
            lineTo(size.width * 0.3f, size.height * 0.9f)
            lineTo(size.width * 0.5f, size.height * 0.8f)
            lineTo(size.width * 0.7f, size.height * 0.9f)
            lineTo(size.width * 0.6f, size.height * 0.6f)
        }
        drawPath(path, color = color, style = Stroke(width = 2.dp.toPx()))
    }
}

@Composable
fun ListsDocumentIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRoundRect(color = color, topLeft = Offset(size.width * 0.2f, size.height * 0.15f), size = Size(size.width * 0.6f, size.height * 0.7f), cornerRadius = CornerRadius(2.dp.toPx()), style = Stroke(width = 2.dp.toPx()))
        drawLine(color = color, start = Offset(size.width * 0.35f, size.height * 0.35f), end = Offset(size.width * 0.65f, size.height * 0.35f), strokeWidth = 2.dp.toPx())
        drawLine(color = color, start = Offset(size.width * 0.35f, size.height * 0.5f), end = Offset(size.width * 0.65f, size.height * 0.5f), strokeWidth = 2.dp.toPx())
        drawLine(color = color, start = Offset(size.width * 0.35f, size.height * 0.65f), end = Offset(size.width * 0.55f, size.height * 0.65f), strokeWidth = 2.dp.toPx())
    }
}

@Composable
fun ListsTrophyIcon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val gold = Color(0xFFFFC107)
        val path = Path().apply {
            moveTo(size.width * 0.3f, size.height * 0.2f)
            lineTo(size.width * 0.7f, size.height * 0.2f)
            lineTo(size.width * 0.65f, size.height * 0.5f)
            cubicTo(size.width * 0.65f, size.height * 0.7f, size.width * 0.35f, size.height * 0.7f, size.width * 0.35f, size.height * 0.5f)
            close()
        }
        drawPath(path, color = gold)
        drawCircle(color = gold, radius = size.width * 0.1f, center = Offset(size.width * 0.25f, size.height * 0.35f), style = Stroke(width = 3.dp.toPx()))
        drawCircle(color = gold, radius = size.width * 0.1f, center = Offset(size.width * 0.75f, size.height * 0.35f), style = Stroke(width = 3.dp.toPx()))
        
        drawLine(color = gold, start = Offset(size.width * 0.5f, size.height * 0.7f), end = Offset(size.width * 0.5f, size.height * 0.85f), strokeWidth = 4.dp.toPx())
        drawRect(color = gold, topLeft = Offset(size.width * 0.35f, size.height * 0.85f), size = Size(size.width * 0.3f, size.height * 0.05f))
    }
}

@Composable
fun ListsBackArrowIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.3f, size.height * 0.3f)
            lineTo(size.width * 0.6f, size.height * 0.5f)
            lineTo(size.width * 0.3f, size.height * 0.7f)
            moveTo(size.width * 0.6f, size.height * 0.5f)
            lineTo(size.width * 0.2f, size.height * 0.5f)
        }
        drawPath(path, color = color, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun ListsListIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val spacing = size.height * 0.25f
        for (i in 0 until 3) {
            val y = size.height * 0.25f + i * spacing
            drawLine(color = color, start = Offset(size.width * 0.2f, y), end = Offset(size.width * 0.3f, y), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(color = color, start = Offset(size.width * 0.45f, y), end = Offset(size.width * 0.8f, y), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

@Composable
fun ListsCodeIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.35f, size.height * 0.35f)
            lineTo(size.width * 0.2f, size.height * 0.5f)
            lineTo(size.width * 0.35f, size.height * 0.65f)
            moveTo(size.width * 0.65f, size.height * 0.35f)
            lineTo(size.width * 0.8f, size.height * 0.5f)
            lineTo(size.width * 0.65f, size.height * 0.65f)
            moveTo(size.width * 0.55f, size.height * 0.3f)
            lineTo(size.width * 0.45f, size.height * 0.7f)
        }
        drawPath(path, color = color, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
fun ListsSaveIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.2f, size.height * 0.3f)
            lineTo(size.width * 0.7f, size.height * 0.2f)
            lineTo(size.width * 0.8f, size.height * 0.3f)
            lineTo(size.width * 0.8f, size.height * 0.7f)
            lineTo(size.width * 0.2f, size.height * 0.8f)
            close()
        }
        drawPath(path, color = color, style = Stroke(width = 2.dp.toPx()))
        drawRect(color = color, topLeft = Offset(size.width * 0.35f, size.height * 0.2f), size = Size(size.width * 0.3f, size.height * 0.2f), style = Stroke(width = 1.5.dp.toPx()))
        drawRect(color = color, topLeft = Offset(size.width * 0.35f, size.height * 0.55f), size = Size(size.width * 0.3f, size.height * 0.25f), style = Stroke(width = 1.5.dp.toPx()))
    }
}

@Composable
fun ListsGridIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = size.width * 0.35f
        val g = size.width * 0.1f
        drawRoundRect(color = color, topLeft = Offset(g, g), size = Size(s, s), cornerRadius = CornerRadius(2.dp.toPx()), style = Stroke(width = 2.dp.toPx()))
        drawRoundRect(color = color, topLeft = Offset(s + g * 2, g), size = Size(s, s), cornerRadius = CornerRadius(2.dp.toPx()), style = Stroke(width = 2.dp.toPx()))
        drawRoundRect(color = color, topLeft = Offset(g, s + g * 2), size = Size(s, s), cornerRadius = CornerRadius(2.dp.toPx()), style = Stroke(width = 2.dp.toPx()))
        drawRoundRect(color = color, topLeft = Offset(s + g * 2, s + g * 2), size = Size(s, s), cornerRadius = CornerRadius(2.dp.toPx()), style = Stroke(width = 2.dp.toPx()))
    }
}

@Composable
fun ListsStatsIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawLine(color = color, start = Offset(w * 0.2f, h * 0.8f), end = Offset(w * 0.8f, h * 0.8f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawRect(color = color, topLeft = Offset(w * 0.25f, h * 0.5f), size = Size(w * 0.12f, h * 0.3f), style = Stroke(width = 2.dp.toPx()))
        drawRect(color = color, topLeft = Offset(w * 0.44f, h * 0.3f), size = Size(w * 0.12f, h * 0.5f), style = Stroke(width = 2.dp.toPx()))
        drawRect(color = color, topLeft = Offset(w * 0.63f, h * 0.4f), size = Size(w * 0.12f, h * 0.4f), style = Stroke(width = 2.dp.toPx()))
    }
}

@Composable
fun ListsProfileIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawCircle(color = color, radius = size.width * 0.25f, center = Offset(size.width * 0.5f, size.height * 0.35f), style = Stroke(width = 2.dp.toPx()))
        val path = Path().apply {
            moveTo(size.width * 0.2f, size.height * 0.85f)
            cubicTo(size.width * 0.2f, size.height * 0.6f, size.width * 0.8f, size.height * 0.6f, size.width * 0.8f, size.height * 0.85f)
        }
        drawPath(path, color = color, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun IOSLikeTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    singleLine: Boolean = true,
    minHeight: androidx.compose.ui.unit.Dp = 48.dp,
    maxHeight: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified,
    onDoubleTap: (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    val focusRequester = remember { FocusRequester() }

    Column(modifier = modifier) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                ),
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )
        }
        TextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { 
                Text(
                    text = placeholder, 
                    style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                ) 
            },
            trailingIcon = trailingIcon,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight, max = maxHeight)
                .focusRequester(focusRequester)
                .pointerInput(onDoubleTap) {
                    if (onDoubleTap == null) return@pointerInput
                    awaitPointerEventScope {
                        var lastClick = 0L
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.type == PointerEventType.Press) {
                                val now = System.currentTimeMillis()
                                if (now - lastClick < 300) {
                                    onDoubleTap()
                                }
                                lastClick = now
                            }
                        }
                    }
                },
            shape = RoundedCornerShape(12.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                cursorColor = MaterialTheme.colorScheme.primary
            ),
            singleLine = singleLine,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface)
        )
    }
}

@Composable
private fun IOSSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onOptionSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<@Composable () -> Unit>? = null
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, title ->
                val isSelected = selectedIndex == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .clickable { onOptionSelected(index) }
                        .then(
                            if (isSelected) Modifier.shadow(
                                elevation = 2.dp,
                                shape = RoundedCornerShape(8.dp)
                            ) else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (icons != null && index < icons.size) {
                            icons[index]()
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DeleteConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        DeleteConfirmationDialogContent(onDismiss = onDismiss, onConfirm = onConfirm)
    }
}

@Composable
fun DeleteConfirmationDialogContent(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth(0.85f)
            .shadow(30.dp, RoundedCornerShape(32.dp), spotColor = Color.Black.copy(alpha = 0.15f))
    ) {
        Column(
            modifier = Modifier
                .padding(32.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFE5E5).copy(alpha = if (isSystemInDarkTheme()) 0.2f else 1.0f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = Color(0xFFD32F2F)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.menu_delete),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 24.sp,
                        letterSpacing = (-0.5).sp
                    )
                )
                Text(
                    text = buildAnnotatedString {
                        append("هل أنت متأكد من حذف هذه القائمة؟\n")
                        withStyle(style = SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))) {
                            append("لا يمكن التراجع عن هذا الإجراء.")
                        }
                    },
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 24.sp,
                        textAlign = TextAlign.Center
                    )
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onConfirm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    elevation = ButtonDefaults.buttonElevation(0.dp)
                ) {
                    Text(
                        stringResource(R.string.menu_delete),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        stringResource(R.string.cancel_button),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun ResetConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        ResetConfirmationDialogContent(onDismiss = onDismiss, onConfirm = onConfirm)
    }
}

@Composable
fun ResetConfirmationDialogContent(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth(0.85f)
            .shadow(30.dp, RoundedCornerShape(32.dp), spotColor = Color.Black.copy(alpha = 0.15f))
    ) {
        Column(
            modifier = Modifier
                .padding(32.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.menu_reset_progress),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 24.sp,
                        letterSpacing = (-0.5).sp
                    )
                )
                Text(
                    text = stringResource(R.string.confirm_reset_msg),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 24.sp,
                        textAlign = TextAlign.Center
                    )
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onConfirm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    elevation = ButtonDefaults.buttonElevation(0.dp)
                ) {
                    Text(
                        stringResource(R.string.done),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        stringResource(R.string.cancel_button),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, apiLevel = 34)
@Composable
fun AddListDialogPreview() {
    GameForMyWordsTheme {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            AddListDialogContent(onDismiss = {}, onSave = {}, categories = emptyList(), onAddCategory = {}, onDeleteCategory = {})
        }
    }
}

@Preview(showBackground = true, apiLevel = 34, name = "Manual Input Mode")
@Composable
fun AddListManualPreview() {
    GameForMyWordsTheme {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            AddListDialogContent(
                onDismiss = {}, 
                initialTab = 2,
                categories = emptyList(),
                onAddCategory = {},
                onDeleteCategory = {},
                onSave = {}
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun ListsScreenPreview() {
    val sampleLists = listOf(
        WordList("كلمات السفر", List(30) { WordData(mapOf()) }, 0.6f, isFavorite = false, colorIndex = 0, iconIndex = 4, lastAccess = System.currentTimeMillis() - 86400000),
        WordList("أساسيات الإنجليزية", List(111) { WordData(mapOf()) }, 0.35f, isFavorite = true, colorIndex = 1, iconIndex = 2, lastAccess = System.currentTimeMillis()),
        WordList("أفعال شائعة", List(81) { WordData(mapOf()) }, 0.25f, isFavorite = false, colorIndex = 2, iconIndex = 3, lastAccess = System.currentTimeMillis() - 172800000),
        WordList("مفردات الأعمال", List(255) { WordData(mapOf()) }, 0.15f, isFavorite = false, colorIndex = 3, iconIndex = 0, lastAccess = System.currentTimeMillis() - 604800000),
        WordList("المعهد الصيفي", List(20) { WordData(mapOf()) }, 0.1f, isFavorite = false, colorIndex = 4, iconIndex = 1, lastAccess = System.currentTimeMillis() - 2592000000)
    )

    var isSearchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    GameForMyWordsTheme {
        Scaffold(
            bottomBar = {
                BottomNavigationBar(
                    onListsClick = {},
                    onStatsClick = {},
                    onProfileClick = {},
                    selectedIndex = 0
                )
            },
            containerColor = BrandBackground
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                ListsHeader(
                    onAddClicked = {},
                    onSearchClicked = { isSearchVisible = !isSearchVisible }
                )
                
                if (isSearchVisible) {
                    ListsSearchBar(
                        query = searchQuery, 
                        onQueryChange = { searchQuery = it },
                        onClearQuery = { searchQuery = "" }
                    )
                }
                
                CategoryTabs(
                    selectedTabIndex = 0,
                    categories = listOf("الكل", "المفضلة", "الإنجليزية", "الدراسة"),
                    onTabSelected = {}
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    itemsIndexed(sampleLists) { _, list ->
                        WordListCard(
                            list = list,
                            onClick = {}
                        )
                    }
                }
            }
        }
    }
}
