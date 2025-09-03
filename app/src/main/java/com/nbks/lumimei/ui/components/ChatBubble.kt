package com.nbks.lumimei.ui.components


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp


@Composable
fun ChatBubble(text: String) {
    Box(modifier = Modifier.fillMaxWidth().padding(6.dp)) {
        Column(modifier = Modifier.align(androidx.compose.ui.Alignment.CenterStart)) {
            Box(modifier = Modifier
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp))
                .padding(12.dp)) {
                Text(text = text)
            }
        }
    }
}