package com.ant.nice.vocabulary

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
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

    var wordDisplayIndex by remember(allWords, categoryId) {
        mutableStateOf(allWords.indexOfFirst { it.categoryId == categoryId })
    }

    var globalIndex by remember { mutableStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }

    var showAddWordDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmationDialog by remember { mutableStateOf(false) }

    val tts: TextToSpeech = remember {
        lateinit var ttsInstance: TextToSpeech
        ttsInstance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsInstance.language = Locale.JAPAN
            }
        }
        ttsInstance
    }

    LaunchedEffect(allWords.size) {
        if (wordDisplayIndex >= allWords.size && allWords.isNotEmpty()) {
            wordDisplayIndex = allWords.size - 1
        }
    }

    tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
        override fun onStart(p0: String?) {}
        override fun onError(p0: String?) {}
        override fun onDone(p0: String?) {
            if (isPlaying && allWords.isNotEmpty()) {
                globalIndex = (globalIndex + 1) % allWords.size
            }
        }
    })

    val wordToDisplay = if (isPlaying) {
        allWords.getOrNull(globalIndex)
    } else {
        allWords.getOrNull(wordDisplayIndex)
    }

    LaunchedEffect(isPlaying, wordToDisplay) {
        if (isPlaying && wordToDisplay != null) {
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
            tts.speak(word.japanese, TextToSpeech.QUEUE_FLUSH, null, "ID")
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
                        Icon(Icons.Filled.ArrowBack, stringResource(id = R.string.back))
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
                            }
                            isPlaying = newIsPlaying
                        },
                        enabled = if (isPlaying) true else wordDisplayIndex != -1
                    ) {
                        Icon(if (isPlaying) Icons.Filled.Stop else Icons.Filled.Sync, stringResource(id = R.string.loop_play))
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
                            wordDisplayIndex = (wordDisplayIndex - 1).coerceAtLeast(0)
                        }
                    },
                    enabled = !isPlaying && wordDisplayIndex > 0
                ) {
                    Icon(Icons.Filled.ArrowBack, stringResource(id = R.string.previous))
                }
                IconButton(
                    onClick = {
                        if (!isPlaying && allWords.isNotEmpty()) {
                            wordDisplayIndex = (wordDisplayIndex + 1).coerceAtMost(allWords.size - 1)
                        }
                    },
                    enabled = !isPlaying && wordDisplayIndex != -1 && wordDisplayIndex < allWords.size - 1
                ) {
                    Icon(Icons.Filled.ArrowForward, stringResource(id = R.string.next))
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
    val viewModel: SettingsViewModel = viewModel()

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
                viewModel.importDatabase(uri)
            }
        }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Filled.ArrowBack, stringResource(id = R.string.back))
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
