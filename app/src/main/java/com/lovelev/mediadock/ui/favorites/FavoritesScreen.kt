package com.lovelev.mediadock.ui.favorites

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.lovelev.mediadock.ui.common.EmptyState
import com.lovelev.mediadock.R
import com.lovelev.mediadock.ui.common.PageHeader
import com.lovelev.mediadock.ui.library.PosterGrid
import com.lovelev.mediadock.ui.theme.Space

@Composable
fun FavoritesScreen(
    vm: FavoritesViewModel,
    onOpenDetail: (paths: List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items by vm.items.collectAsState()
    val progress by vm.progress.collectAsState()

    Column(modifier.fillMaxSize()) {
        PageHeader(
            title = stringResource(R.string.favorites_title),
            subtitle = if (items.isNotEmpty()) "共 ${items.size} 部" else null,
            modifier = Modifier.padding(horizontal = Space.lg),
        )
        if (items.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.FavoriteBorder,
                label = stringResource(R.string.favorites_empty),
                modifier = Modifier.weight(1f),
            )
        } else {
            PosterGrid(
                items = items,
                progress = progress,
                onOpenDetail = onOpenDetail,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
