package com.makoallc.whereonearth

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.makoallc.whereonearth.crash.CrashHandler

/**
 * Launcher activity.
 *
 * First job on every start: if the previous run crashed, hand over to the
 * crash screen before anything else is shown. Otherwise this hosts the
 * game UI (currently a placeholder home screen; the playable game lands in
 * the stage-1 issues).
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (CrashHandler.hasPendingCrash(this)) {
            startActivity(CrashHandler.crashActivityIntent(this))
            finish()
            return
        }

        setContent {
            MaterialTheme {
                HomeScreen()
            }
        }
    }
}

@Composable
private fun HomeScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("WhereOnEarth", style = MaterialTheme.typography.headlineLarge)
        Text("The game is under construction — the playable core comes first.")
    }
}
