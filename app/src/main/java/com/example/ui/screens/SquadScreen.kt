package com.example.ui.screens

import android.content.ClipData
import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.logic.BundleCodec
import com.example.domain.model.SquadMember
import com.example.ui.components.GabelwurfCard
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosSectionHeader
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.Tactile3DButtonStyle
import com.example.ui.state.GabelwurfUiState
import com.example.ui.theme.CheerCoral
import kotlinx.coroutines.launch

@Composable
fun SquadScreen(
    state: GabelwurfUiState,
    onUpdateDisplayName: (String) -> Unit,
    onRedeemInviteOrBundle: (String) -> Unit,
    onCheerMember: (String) -> Unit,
    onRemoveMember: (String) -> Unit,
    onShowToast: (String) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) focusManager.clearFocus()
    }

    val profile = state.socialProfile
    val reducedMotion = LocalReducedMotion.current
    var nameInput by remember { mutableStateOf(profile?.displayName ?: "Du") }
    var inviteInput by remember { mutableStateOf("") }
    var memberToDelete by remember { mutableStateOf<SquadMember?>(null) }

    LaunchedEffect(profile?.displayName) {
        if (profile != null) nameInput = profile.displayName
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "own_profile", contentType = "squad_profile") {
            Column {
                IosSectionHeader("Eigenes Profil")
                GabelwurfCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it },
                                label = { Text("Anzeigename", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (nameInput.isNotBlank() && nameInput != profile?.displayName) {
                                            onUpdateDisplayName(nameInput)
                                            focusManager.clearFocus()
                                        }
                                    }
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Tactile3DButton(
                                onClick = {
                                    onUpdateDisplayName(nameInput)
                                    focusManager.clearFocus()
                                },
                                enabled = nameInput.isNotBlank() && nameInput != profile?.displayName,
                                style = Tactile3DButtonStyle.SECONDARY_DARK,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier.padding(bottom = 2.dp)
                            ) {
                                Text("Sichern", maxLines = 1, softWrap = false)
                            }
                        }

                        if (profile != null) {
                            val personalCode = BundleCodec.personalInviteCode(profile)
                            val inviteUrl = BundleCodec.encodeSquadInviteUrl(profile)
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "DEIN EINLADUNGSCODE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = personalCode,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            letterSpacing = 1.2.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = "Teile diesen Code oder Link mit Freunden.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Tactile3DButton(
                                    onClick = {
                                        scope.launch {
                                            clipboard.setClipEntry(
                                                ClipEntry(ClipData.newPlainText("Gabelwurf Einladung", inviteUrl))
                                            )
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onShowToast("Einladungslink kopiert")
                                        }
                                    },
                                    style = Tactile3DButtonStyle.SECONDARY_DARK,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("copy_invite_link_button")
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Kopieren", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                                Tactile3DButton(
                                    onClick = {
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "Tritt meinem Gabelwurf-Squad bei: $inviteUrl")
                                        }
                                        runCatching {
                                            context.startActivity(Intent.createChooser(sendIntent, "Squad-Einladung teilen"))
                                        }.onFailure {
                                            onShowToast(context.getString(R.string.share_unavailable))
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Teilen", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "redeem_link", contentType = "squad_redeem") {
            Column {
                IosSectionHeader("Einladen & Importieren")
                GabelwurfCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = inviteInput,
                            onValueChange = { inviteInput = it },
                            label = { Text("Code oder Link", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            placeholder = { Text("z. B. GW-A1B2C3 oder Link", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            supportingText = {
                                Text("Für Squad-Codes, Einladungslinks und geteilte Mahlzeiten.")
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (inviteInput.isNotBlank()) {
                                        onRedeemInviteOrBundle(inviteInput)
                                        inviteInput = ""
                                        focusManager.clearFocus()
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("squad_redeem_input")
                        )
                        Tactile3DButton(
                            onClick = {
                                onRedeemInviteOrBundle(inviteInput)
                                inviteInput = ""
                                focusManager.clearFocus()
                            },
                            enabled = inviteInput.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("squad_redeem_button")
                        ) {
                            Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Code einlösen", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item(key = "members_group", contentType = "squad_members") {
            Column {
                IosSectionHeader("Squad-Mitglieder (${state.squadMembers.size})")
                GabelwurfCard {
                    Column {
                        if (state.squadMembers.isEmpty()) {
                            Text(
                                text = "Noch keine Mitglieder. Teile deinen Code oder löse einen Einladungslink ein.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        } else {
                            state.squadMembers.forEachIndexed { idx, member ->
                                if (idx > 0) IosHairlineDivider()
                                SquadMemberRow(
                                    member = member,
                                    reducedMotion = reducedMotion,
                                    onCheer = { onCheerMember(member.id) },
                                    onRequestDelete = { memberToDelete = member }
                                )
                            }
                        }
                        IosHairlineDivider()
                        Text(
                            text = "Squad & Cheers werden vollständig lokal auf diesem Gerät gespeichert – ohne Cloud-Server oder Konto.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }

    memberToDelete?.let { member ->
        AlertDialog(
            onDismissRequest = { memberToDelete = null },
            title = { Text("Mitglied entfernen?") },
            text = { Text("Möchtest du ${member.name} wirklich aus deinem Squad entfernen?") },
            confirmButton = {
                Tactile3DButton(
                    onClick = {
                        onRemoveMember(member.id)
                        memberToDelete = null
                    },
                    style = Tactile3DButtonStyle.DESTRUCTIVE_DARK
                ) { Text("Entfernen", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            },
            dismissButton = {
                TextButton(onClick = { memberToDelete = null }) { Text("Abbrechen") }
            }
        )
    }
}

@Composable
private fun SquadMemberRow(
    member: SquadMember,
    reducedMotion: Boolean,
    onCheer: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val cheerAnim = remember { Animatable(1f) }
    val subtitleText = remember(member.cheersCount, member.code) {
        val cheersLabel = if (member.cheersCount == 1) "1 Cheer" else "${member.cheersCount} Cheers"
        if (!member.code.isNullOrBlank()) "$cheersLabel · ${member.code}" else cheersLabel
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = member.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Tactile3DButton(
            onClick = {
                if (!reducedMotion) {
                    scope.launch {
                        cheerAnim.animateTo(
                            targetValue = 1.38f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = 900f
                            )
                        )
                        cheerAnim.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = 600f
                            )
                        )
                    }
                }
                onCheer()
            },
            style = Tactile3DButtonStyle.SECONDARY_DARK,
            lipDepth = 3.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
            modifier = Modifier.testTag("cheer_member_${member.id}")
        ) {
            Icon(
                imageVector = Icons.Filled.Celebration,
                contentDescription = "Cheer geben",
                tint = CheerCoral,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer {
                        val s = cheerAnim.value
                        scaleX = s
                        scaleY = s
                    }
            )
            Spacer(Modifier.size(5.dp))
            Text("Cheer", maxLines = 1, softWrap = false)
        }
        IconButton(onClick = onRequestDelete) {
            Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = "Mitglied entfernen",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
