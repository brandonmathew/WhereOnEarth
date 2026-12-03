package com.makoallc.whereonearth.crash

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.makoallc.whereonearth.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The crash screen, shown on the launch after a crash.
 *
 * Plain language first ("the game crashed"), then the player's choices:
 * restart the game, copy the report, share/send it, or dismiss it (which
 * clears the saved log). The report itself is one tap away, not forced on
 * the player.
 */
class CrashActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                CrashScreen(
                    onRestart = {
                        CrashHandler.clear(this)
                        startActivity(
                            Intent(this, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        )
                        finish()
                    },
                    onCopy = { report ->
                        val clipboard =
                            getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("WhereOnEarth crash report", report))
                        Toast.makeText(this, "Crash report copied", Toast.LENGTH_SHORT).show()
                    },
                    onShare = { report ->
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "WhereOnEarth crash report")
                            putExtra(Intent.EXTRA_TEXT, report)
                        }
                        startActivity(Intent.createChooser(send, "Send crash report"))
                    },
                    onDismiss = {
                        CrashHandler.clear(this)
                        finish()
                    },
                )
            }
        }
    }
}

@Composable
private fun CrashScreen(
    onRestart: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var report by remember { mutableStateOf("") }
    var showReport by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(Unit) {
        // File IO off the main thread.
        report = withContext(Dispatchers.IO) { CrashHandler.loadLog(context) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("The game crashed", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Sorry about that. A crash report was saved on this device — " +
                "nothing has been sent anywhere. You can restart and keep " +
                "playing, or send the report so the bug can be fixed."
        )
        Button(onClick = onRestart) { Text("Restart the game") }
        TextButton(onClick = { showReport = !showReport }) {
            Text(if (showReport) "Hide the report" else "View the report")
        }
        if (showReport) {
            Text(
                report.ifEmpty { "No saved report found." },
                style = MaterialTheme.typography.bodySmall,
            )
        }
        TextButton(onClick = { onCopy(report) }) { Text("Copy the report") }
        TextButton(onClick = { onShare(report) }) { Text("Send the report") }
        TextButton(onClick = onDismiss) { Text("Dismiss and clear the report") }
    }
}
