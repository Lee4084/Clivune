package com.example.clivune

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.clivune.ui.*
class MainActivity:ComponentActivity(){
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState);enableEdgeToEdge()
        val demo=BuildConfig.DEBUG && intent.getBooleanExtra("demo",false)
        val previewPage=if(demo)intent.getStringExtra("page")else null
        setContent{
            val vm:JournalViewModel=viewModel(factory=object:ViewModelProvider.Factory{
                @Suppress("UNCHECKED_CAST") override fun <T:ViewModel> create(modelClass:Class<T>):T=JournalViewModel(application,demo,BuildConfig.DEBUG && (!demo || intent.getBooleanExtra("siteTest",false))) as T
            })
            ClivuneApp(vm,previewPage,intent.getStringExtra("watchFilm"))
        }
    }
}
