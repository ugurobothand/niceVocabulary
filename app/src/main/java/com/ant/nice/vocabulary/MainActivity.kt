package com.ant.nice.vocabulary

import android.app.Application
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ant.nice.vocabulary.ui.theme.NiceVocabularyTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            NiceVocabularyTheme {
                val navController = rememberNavController()

                NavHost(navController, startDestination = "category") {

                    composable("category") {
                        CategoryScreen(navController)
                    }

                    composable("word/{categoryId}") { backStack ->
                        val id = backStack.arguments?.getString("categoryId")!!.toInt()
                        WordScreen(navController, id)
                    }

                    composable("settings") {
                        SettingsScreen(navController)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryScreen(navController: NavController) {

    val context = LocalContext.current
    val viewModel: CategoryViewModel =
        viewModel(factory = ViewModelProvider.AndroidViewModelFactory(context.applicationContext as Application))

    val list by viewModel.categories.collectAsState(initial = emptyList())
    var expandedState by remember { mutableStateOf(mapOf<Int, Boolean>()) }

    var showAddParentCategoryDialog by remember { mutableStateOf(false) }
    var subCategoryParent by remember { mutableStateOf<CategoryEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.table_of_contents)) },
                actions = {
                    IconButton(onClick = { navController.navigate("settings") }) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(id = R.string.settings))
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddParentCategoryDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(id = R.string.add_category))
            }
        }
    ) { paddingValues ->

        if (showAddParentCategoryDialog) {
            CreateCategoryDialog(
                title = stringResource(id = R.string.add_main_category_title),
                onConfirm = { name ->
                    viewModel.addCategory(name)
                    showAddParentCategoryDialog = false
                },
                onDismiss = { showAddParentCategoryDialog = false }
            )
        }

        subCategoryParent?.let { parent ->
            CreateCategoryDialog(
                title = stringResource(id = R.string.add_sub_category),
                onConfirm = { name ->
                    viewModel.addSubCategory(name, parent.id)
                    subCategoryParent = null
                },
                onDismiss = { subCategoryParent = null }
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            itemsIndexed(list, key = { _, item -> item.category.id }) { index, categoryWithSubCategories ->
                val category = categoryWithSubCategories.category
                val isExpanded = expandedState[category.id] ?: false
                val backgroundColor = if (isExpanded) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent

                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(backgroundColor)
                            .clickable {
                                expandedState = expandedState
                                    .toMutableMap()
                                    .apply {
                                        this[category.id] = !(expandedState[category.id] ?: false)
                                    }
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${(index + 1).toString().padStart(3, '0')} ${category.name}",
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = { subCategoryParent = category }) {
                            Text(stringResource(id = R.string.add_sub_category))
                        }
                    }

                    if (isExpanded) {
                        Column {
                            categoryWithSubCategories.subCategories.forEachIndexed { subIndex, subCategory ->
                                Text(
                                    text = "${(index + 1).toString().padStart(3, '0')}-${subIndex + 1} ${subCategory.name}",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            navController.navigate("word/${subCategory.id}")
                                        }
                                        .padding(start = 32.dp, top = 8.dp, end = 16.dp, bottom = 8.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordScreen(navController: NavController, categoryId: Int) {

    val context = LocalContext.current
    val viewModel: WordViewModel =
        viewModel(factory = ViewModelProvider.AndroidViewModelFactory(context.applicationContext as Application))

    val allWords by viewModel.allWords.collectAsState(initial = emptyList())
    val allCategories by viewModel.allCategories.collectAsState(initial = emptyList())
    val categoryWordIndices = allWords.mapIndexedNotNull { index, word ->
        if (word.categoryId == categoryId) index else null
    }

    var wordDisplayIndex by remember(categoryId) {
        mutableStateOf(allWords.indexOfFirst { it.categoryId == categoryId })
    }

    var globalIndex by remember { mutableStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }

    var showAddWordDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmationDialog by remember { mutableStateOf(false) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    val tts: TextToSpeech = remember {
        lateinit var ttsInstance: TextToSpeech
        ttsInstance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = ttsInstance.setLanguage(Locale.JAPAN)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    mainHandler.post {
                        Toast.makeText(
                            context,
                            context.getString(R.string.tts_japanese_not_available),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
        ttsInstance
    }

    LaunchedEffect(allWords) {
        val currentWord = allWords.getOrNull(wordDisplayIndex)
        if (currentWord == null || currentWord.categoryId != categoryId) {
            wordDisplayIndex = allWords.indexOfFirst { it.categoryId == categoryId }
        }
    }

    val latestIsPlayingState = rememberUpdatedState(isPlaying)
    val latestAllWordsState = rememberUpdatedState(allWords)

    DisposableEffect(tts) {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onError(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                mainHandler.post {
                    if (latestIsPlayingState.value && latestAllWordsState.value.isNotEmpty()) {
                        globalIndex = (globalIndex + 1) % latestAllWordsState.value.size
                    }
                }
            }
        })
        onDispose { tts.setOnUtteranceProgressListener(null) }
    }

    val wordToDisplay = if (isPlaying) {
        allWords.getOrNull(globalIndex)
    } else {
        allWords.getOrNull(wordDisplayIndex)
    }

    LaunchedEffect(isPlaying, wordToDisplay) {
        if (isPlaying && wordToDisplay != null) {
            tts.setLanguage(Locale.JAPAN)
            tts.speak(wordToDisplay.japanese, TextToSpeech.QUEUE_FLUSH, null, "ID")
        }
    }


    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    fun playWord(word: WordEntity?) {
        if (word != null) {
            tts.setLanguage(Locale.JAPAN)
            tts.speak(word.japanese, TextToSpeech.QUEUE_FLUSH, null, "ID")
        }
    }

    fun stopOnCurrentWord() {
        if (isPlaying && wordToDisplay != null) {
            wordDisplayIndex = globalIndex
            isPlaying = false
            tts.stop()
        }
    }

    fun getWordNumber(word: WordEntity): String {
        var parentCategoryIndex = -1
        var subCategoryIndex = -1
        var wordIndex = -1

        for ((pIndex, pCat) in allCategories.withIndex()) {
            for ((sIndex, sCat) in pCat.subCategories.withIndex()) {
                if (sCat.id == word.categoryId) {
                    parentCategoryIndex = pIndex
                    subCategoryIndex = sIndex
                    break
                }
            }
            if (parentCategoryIndex != -1) break
        }
        if (parentCategoryIndex != -1 && subCategoryIndex != -1) {
            val wordsInCategory = allWords.filter { it.categoryId == word.categoryId }
            wordIndex = wordsInCategory.indexOf(word)
        }

        return if (parentCategoryIndex != -1 && subCategoryIndex != -1 && wordIndex != -1) {
            "${(parentCategoryIndex + 1).toString().padStart(3, '0')}-${subCategoryIndex + 1}-${wordIndex + 1}"
        } else {
            ""
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.word)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(id = R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (wordToDisplay != null) {
                            showDeleteConfirmationDialog = true
                        }
                    }) {
                        Icon(Icons.Filled.Delete, stringResource(id = R.string.delete))
                    }
                    IconButton(onClick = {
                        navController.navigate("category") {
                            popUpTo("category") { inclusive = true }
                        }
                    }) {
                        Icon(Icons.Filled.Home, stringResource(id = R.string.home))
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddWordDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(id = R.string.add_word))
            }
        },
        bottomBar = {
            BottomAppBar {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    IconButton(onClick = { playWord(wordToDisplay) }) {
                        Icon(Icons.Filled.PlayArrow, stringResource(id = R.string.play))
                    }
                    IconButton(
                        onClick = {
                            val newIsPlaying = !isPlaying
                            if (newIsPlaying) {
                                globalIndex = wordDisplayIndex
                                isPlaying = true
                            } else {
                                stopOnCurrentWord()
                            }
                        },
                        enabled = if (isPlaying) true else wordDisplayIndex != -1
                    ) {
                        Icon(if (isPlaying) Icons.Filled.Stop else Icons.Filled.Sync, stringResource(id = R.string.loop_play))
                    }
                    IconButton(
                        onClick = { stopOnCurrentWord() },
                        enabled = isPlaying && wordToDisplay != null
                    ) {
                        Icon(Icons.Filled.Stop, stringResource(id = R.string.stop_on_current_word))
                    }
                }
            }
        }
    ) { paddingValues ->

        if (showAddWordDialog) {
            AddWordDialog(
                onDismiss = { showAddWordDialog = false },
                onAddWord = { japanese, meaning ->
                    viewModel.addWord(categoryId, japanese, meaning)
                    showAddWordDialog = false
                }
            )
        }

        if (showDeleteConfirmationDialog) {
            DeleteConfirmationDialog(
                onConfirm = {
                    wordToDisplay?.let { viewModel.delete(it) }
                    showDeleteConfirmationDialog = false
                },
                onDismiss = { showDeleteConfirmationDialog = false }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Word display area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(4f), // Takes up 4/5 of the vertical space
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (wordToDisplay != null) {
                        Text(text = getWordNumber(wordToDisplay))
                        Text(text = wordToDisplay.japanese, style = MaterialTheme.typography.displayMedium)
                        Text(text = wordToDisplay.meaning, style = MaterialTheme.typography.headlineSmall)
                    } else {
                        Text(stringResource(id = R.string.no_words_in_category))
                    }
                }
            }

            // Navigation buttons area
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(2f) // Takes up 2/5 of the vertical space
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (!isPlaying) {
                            val currentPosition = categoryWordIndices.indexOf(wordDisplayIndex)
                            if (currentPosition > 0) {
                                wordDisplayIndex = categoryWordIndices[currentPosition - 1]
                            }
                        }
                    },
                    enabled = !isPlaying && categoryWordIndices.indexOf(wordDisplayIndex) > 0
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(id = R.string.previous))
                }
                IconButton(
                    onClick = {
                        if (!isPlaying) {
                            val currentPosition = categoryWordIndices.indexOf(wordDisplayIndex)
                            if (currentPosition in 0 until categoryWordIndices.lastIndex) {
                                wordDisplayIndex = categoryWordIndices[currentPosition + 1]
                            }
                        }
                    },
                    enabled = !isPlaying &&
                        categoryWordIndices.indexOf(wordDisplayIndex) in 0 until categoryWordIndices.lastIndex
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, stringResource(id = R.string.next))
                }
            }
        }
    }
}


@Composable
fun AddWordDialog(
    onDismiss: () -> Unit,
    onAddWord: (String, String) -> Unit
) {
    var japanese by remember { mutableStateOf("") }
    var meaning by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(id = R.string.add_new_word_title)) },
        text = {
            Column {
                TextField(
                    value = japanese,
                    onValueChange = { japanese = it },
                    label = { Text(stringResource(id = R.string.word)) }
                )
                TextField(
                    value = meaning,
                    onValueChange = { meaning = it },
                    label = { Text(stringResource(id = R.string.meaning)) }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (japanese.isNotBlank() && meaning.isNotBlank()) {
                        onAddWord(japanese, meaning)
                    }
                }
            ) {
                Text(stringResource(id = R.string.add))
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(id = R.string.cancel))
            }
        }
    )
}

@Composable
fun CreateCategoryDialog(
    title: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            TextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(id = R.string.category_name)) }
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(name)
                    }
                }
            ) {
                Text(stringResource(id = R.string.add))
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(id = R.string.cancel))
            }
        }
    )
}

@Composable
fun DeleteConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(id = R.string.delete_word_title)) },
        text = { Text(stringResource(id = R.string.delete_word_confirmation)) },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text(stringResource(id = R.string.delete))
            }
        },
        dismissButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(id = R.string.cancel))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val viewModel: SettingsViewModel = viewModel()

    fun restartApp() {
        val restartIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        restartIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        if (restartIntent != null) {
            context.startActivity(restartIntent)
            (context as? Activity)?.finish()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.exportDatabase(uri)
            }
        }
    )

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.importDatabase(uri) {
                    restartApp()
                }
            }
        }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(id = R.string.back))
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = { exportLauncher.launch("nihongo_vocabulary_backup.db") }) {
                Text(stringResource(id = R.string.export_database))
            }
            Button(onClick = { importLauncher.launch("*/*") }) {
                Text(stringResource(id = R.string.import_database))
            }
        }
    }
}
