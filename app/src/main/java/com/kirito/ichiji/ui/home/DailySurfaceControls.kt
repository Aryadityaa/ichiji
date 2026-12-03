package com.kirito.ichiji.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.kirito.ichiji.R
import com.kirito.ichiji.ui.components.PastelCard
import com.kirito.ichiji.ui.widget.lockScreenGuide

@Composable
internal fun WidgetGuide() {
    val context = LocalContext.current
    var lockGuide by remember(context) { mutableIntStateOf(lockScreenGuide(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { lockGuide = lockScreenGuide(context) }

    PastelCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SurfaceHeading(R.string.widget_guide_title)
            Text(stringResource(R.string.widget_home_guide))
            Text(stringResource(lockGuide))
            Text(stringResource(R.string.background_update_help))
        }
    }
}

@Composable
private fun SurfaceHeading(label: Int) {
    Text(stringResource(label), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}
