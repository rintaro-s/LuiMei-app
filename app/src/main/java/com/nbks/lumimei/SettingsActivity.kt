package com.nbks.lumimei

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import com.nbks.lumimei.ui.theme.LumiMeiTheme

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LumiMeiTheme {
                Surface { SettingsScreen(navController = androidx.navigation.compose.rememberNavController()) }
            }
        }
    }
}

