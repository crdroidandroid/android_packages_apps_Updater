/*
 * SPDX-FileCopyrightText: crDroid Android Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.updater.updates

import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.net.toUri
import com.android.settingslib.spa.framework.theme.SettingsDimension
import com.android.settingslib.spa.framework.theme.SettingsShape
import com.android.settingslib.spa.framework.theme.SettingsSpace
import com.android.settingslib.spa.widget.ui.Category
import org.lineageos.updater.R
import org.lineageos.updater.data.ChangelogState
import org.lineageos.updater.deviceinfo.DeviceInfoUtils

private const val COLLAPSED_MAX_LINES = 8
private const val EXPANDED_MAX_LINES = 30

@Composable
fun ChangelogCard(
    state: ChangelogState,
    modifier: Modifier = Modifier,
) {
    if (state is ChangelogState.Idle) return

    Category(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SettingsShape.CornerExtraSmall2)
                .background(MaterialTheme.colorScheme.surfaceBright)
                .padding(
                    start = SettingsDimension.itemPaddingStart,
                    end = SettingsDimension.itemPaddingEnd,
                    top = SettingsDimension.itemPaddingVertical,
                    bottom = SettingsSpace.extraSmall4,
                )
                .animateContentSize(),
        ) {
            Text(
                text = stringResource(R.string.updater_changelog_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = SettingsSpace.extraSmall4),
            )

            when (state) {
                ChangelogState.Loading -> StatusText(stringResource(R.string.updater_changelog_loading))
                ChangelogState.Error -> StatusText(stringResource(R.string.updater_changelog_failed))
                is ChangelogState.Loaded -> if (state.text.isBlank()) {
                    StatusText(stringResource(R.string.updater_changelog_empty))
                } else {
                    ChangelogText(state.text)
                }

                ChangelogState.Idle -> Unit
            }
        }
    }
}

@Composable
private fun StatusText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = SettingsDimension.itemPaddingVertical),
    )
}

@Composable
private fun ColumnScope.ChangelogText(text: String) {
    val context = LocalContext.current
    var expanded by rememberSaveable(text) { mutableStateOf(false) }
    var collapsedOverflow by remember(text) { mutableStateOf(false) }
    var expandedOverflow by remember(text) { mutableStateOf(false) }

    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = if (expanded) EXPANDED_MAX_LINES else COLLAPSED_MAX_LINES,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = {
            if (expanded) {
                expandedOverflow = it.hasVisualOverflow
            } else {
                collapsedOverflow = it.hasVisualOverflow
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )

    if (expanded || collapsedOverflow) {
        Row(modifier = Modifier.align(Alignment.End)) {
            if (expanded && expandedOverflow) {
                TextButton(
                    onClick = {
                        val url = context.getString(
                            R.string.menu_changelog_url,
                            DeviceInfoUtils.device,
                        )
                        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
                    },
                ) {
                    Text(text = stringResource(R.string.updater_changelog_show_complete))
                }
            }
            TextButton(onClick = { expanded = !expanded }) {
                Text(
                    text = stringResource(
                        if (expanded) R.string.updater_changelog_show_less
                        else R.string.updater_changelog_show_more
                    )
                )
            }
        }
    } else {
        Spacer(modifier = Modifier.height(SettingsDimension.itemPaddingVertical))
    }
}
