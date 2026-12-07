package cz.cvut.fel.dcgi.pan.boardgameclub.ui

import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable

@Composable
fun EmptyScreen(topBar: @Composable () -> Unit) {
    Scaffold(topBar = topBar) { }
}
