package com.quran.app2.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * Shared interaction modifier for custom controls:
 * themed ripple, accessibility click semantics and a 48dp minimum touch target.
 * Prefer Material interactive components when they fit the design.
 */
fun Modifier.quranClickable(
    enabled: Boolean = true,
    role: Role? = Role.Button,
    onClick: () -> Unit
): Modifier = this
    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
    .clickable(enabled = enabled, role = role, onClick = onClick)
