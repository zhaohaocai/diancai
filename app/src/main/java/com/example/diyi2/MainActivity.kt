package com.example.diyi2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.diyi2.ui.DianCaiApp
import com.example.diyi2.ui.theme.第一个Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            第一个Theme {
                DianCaiApp()
            }
        }
    }
}
