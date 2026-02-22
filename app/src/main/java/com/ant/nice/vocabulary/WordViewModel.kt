package com.ant.nice.vocabulary

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class WordViewModel(application: Application) :
    AndroidViewModel(application) {

    private val dao = AppDatabase.getDatabase(application).dao()

    val allWords = dao.getAllWords()
    val allCategories = dao.getParentCategoriesWithSubCategories()

    fun getWords(categoryId: Int) = dao.getWords(categoryId)

    fun addWord(categoryId: Int, jp: String, meaning: String) {
        viewModelScope.launch {
            dao.insertWord(
                WordEntity(
                    categoryId = categoryId,
                    japanese = jp,
                    meaning = meaning
                )
            )
        }
    }

    fun delete(word: WordEntity) {
        viewModelScope.launch {
            dao.deleteWord(word)
        }
    }
}