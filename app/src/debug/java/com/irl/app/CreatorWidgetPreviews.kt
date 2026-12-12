package com.irl.app

import android.view.View
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.irl.app.ui.IrlButton
import com.irl.app.widget.IrlWidgets
import com.irl.app.widget.WidgetContent

@Composable
internal fun CreatorWidgetPreviews() {
    var index by remember { mutableIntStateOf(-1) }
    var done by remember { mutableStateOf(false) }
    IrlButton(if (index < 0) "Preview home widgets" else "Next widget preview", {
        index = (index + 1) % 3
        done = false
    })
    if (index < 0) return
    key(index, done) {
        AndroidView(factory = { context ->
            val content = when (index) {
                0 -> WidgetContent("Screen time today", "52m", "Yesterday 1h 12m")
                1 -> if (done) WidgetContent("Active task", "No active task", "Sample task completed.")
                    else WidgetContent("Active task", "Read a chapter", taskId = "sample", deadline = System.currentTimeMillis() + 300_000)
                else -> WidgetContent("Weekly progress", "9h eligible", "Latest complete week · 1h less")
            }
            IrlWidgets.render(context, content, openTasks = index == 1, preview = true).apply(context, null).also { view ->
                view.findViewById<View>(R.id.widget_done)?.setOnClickListener { done = true }
            }
        }, modifier = Modifier.fillMaxWidth().height(152.dp))
    }
}
