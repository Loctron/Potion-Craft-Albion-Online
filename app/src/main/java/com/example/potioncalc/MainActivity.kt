package com.example.potioncalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import com.example.potioncalc.ui.navigation.PotionCalcRoot
import com.example.potioncalc.ui.theme.Ink
import com.example.potioncalc.ui.theme.InkSoft
import com.example.potioncalc.ui.theme.PotionCalcTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(InkSoft.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(InkSoft.toArgb()),
        )
        super.onCreate(savedInstanceState)
        val container = (application as PotionCalcApp).container
        setContent {
            PotionCalcTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    PotionCalcRoot(container)
                }
            }
        }
    }
}
