package com.ant.nice.vocabulary

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class CategoryViewModel(application: Application) :
    AndroidViewModel(application) {

    private val dao = AppDatabase.getDatabase(application).dao()
    val categories = dao.getParentCategoriesWithSubCategories()

    fun addCategory(name: String) {
        viewModelScope.launch {
            dao.insertCategory(CategoryEntity(name = name, parentId = null))
        }
    }

    fun addSubCategory(name: String, parentId: Int) {
        viewModelScope.launch {
            dao.insertCategory(CategoryEntity(name = name, parentId = parentId))
        }
    }

    fun delete(category: CategoryEntity) {
        viewModelScope.launch {
            dao.deleteCategory(category)
        }
    }
}