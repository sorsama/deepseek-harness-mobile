package com.labteto.dshmobile.ui.screens.models

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.labteto.dshmobile.R
import com.labteto.dshmobile.models.AccountStatus
import com.labteto.dshmobile.models.EditorResult
import com.labteto.dshmobile.models.EditorWork
import com.labteto.dshmobile.models.KeyProblem
import com.labteto.dshmobile.models.ModelsController
import com.labteto.dshmobile.models.ModelsNotice
import com.labteto.dshmobile.models.ModelsPhase
import com.labteto.dshmobile.models.ModelsState
import com.labteto.dshmobile.models.ModelsTarget
import com.labteto.dshmobile.models.ProfileProblem
import com.labteto.dshmobile.models.ProviderFamily
import com.labteto.dshmobile.models.ProviderRow
import com.labteto.dshmobile.models.baseUrlLooksValid
import com.labteto.dshmobile.models.keyProblemOf
import com.labteto.dshmobile.ui.components.DsButton
import com.labteto.dshmobile.ui.components.DsButtonSize
import com.labteto.dshmobile.ui.components.DsButtonVariant
import com.labteto.dshmobile.ui.components.DsDialog
import com.labteto.dshmobile.ui.components.DsFullScreenDialog
import com.labteto.dshmobile.ui.components.DsIconButton
import com.labteto.dshmobile.ui.components.DsIcons
import com.labteto.dshmobile.ui.components.DsToastHost
import com.labteto.dshmobile.ui.components.FeatherIcons
import com.labteto.dshmobile.ui.components.NoCopyTextToolbar
import com.labteto.dshmobile.ui.components.SecureContent
import com.labteto.dshmobile.ui.components.rememberDsHaptics
import com.labteto.dshmobile.ui.components.rememberDsToast
import com.labteto.dshmobile.ui.screens.main.technicalDisplay
import com.labteto.dshmobile.ui.screens.runtime.DialogButtons
import com.labteto.dshmobile.ui.screens.runtime.rememberPageVisibility
import com.labteto.dshmobile.ui.theme.DsShapes
import com.labteto.dshmobile.ui.theme.DsSpacing
import com.labteto.dshmobile.ui.theme.DsTheme
import com.labteto.dshmobile.ui.theme.DsType

/**
 * Models and API keys: a provider directory, default model picker and focused provider editor.
 * Everything is written to the harness and kept there; see [ModelsController].
 *
 * The page is its own window with `FLAG_SECURE` ([SecureContent]), so a key on screen is not in
 * the recents thumbnail or a screenshot. The key's text lives only in this composition: never in
 * a saved-state bundle, the controller's state, a log line or the clipboard.
 *
 * [target] is resolved once when the page opens: the connected harness, or the built-in one
 * reached on its own before the app connects to it.
 */
@Composable
fun ModelsScreen(
    target: suspend () -> ModelsTarget?,
    onClose: () -> Unit,
    onChanged: () -> Unit = {},
    accountStatus: AccountStatus = AccountStatus.Unknown,
    canSignInOnPhone: Boolean = false,
    onOpenAccount: ((autoStart: Boolean) -> Unit)? = null,
    accountRevision: Int = 0,
) {
    val page = rememberPageVisibility(onClose)
    val scope = rememberCoroutineScope()
    var controller by remember { mutableStateOf<ModelsController?>(null) }
    var unreachable by remember { mutableStateOf(false) }
    var hostLabel by remember { mutableStateOf("") }
    var loadedAccountRevision by remember { mutableStateOf(accountRevision) }
    LaunchedEffect(Unit) {
        val resolved = target()
        if (resolved == null) {
            unreachable = true
        } else {
            hostLabel = resolved.hostLabel
            controller = ModelsController(resolved.port, scope, resolved.cleartext, onChanged = onChanged).also { it.load() }
        }
    }
    LaunchedEffect(controller, accountRevision) {
        val active = controller ?: return@LaunchedEffect
        if (accountRevision != loadedAccountRevision) {
            loadedAccountRevision = accountRevision
            active.load()
        }
    }

    var picking by remember { mutableStateOf(false) }
    fun back() {
        val state = controller?.state?.value
        when {
            state?.editor != null -> controller?.close()
            state?.savingDefault == true -> return
            picking -> picking = false
            else -> page.hide()
        }
    }

    DsFullScreenDialog(onDismissRequest = ::back, visibleState = page.state, onWindowReady = page::show) {
        SecureContent()
        val c = controller
        val state = c?.state?.collectAsState()?.value ?: ModelsState()
        val directory = state.directory
        val editor = state.editor
        val row = state.editing
        val toast = rememberDsToast()
        val haptics = rememberDsHaptics()
        val list = rememberLazyListState()
        var query by remember { mutableStateOf("") }
        val message = state.notice?.let { noticeText(it) }
        LaunchedEffect(state.notice) {
            if (message != null && c != null) {
                haptics.confirm()
                toast.second(message)
                query = ""
                list.scrollToItem(0)
                c.dismissNotice()
            }
        }
        val choosing = picking && directory?.catalog != null && state.phase == ModelsPhase.Ready
        val overview = !choosing && editor == null
        Column(
            Modifier.weight(1f).align(Alignment.CenterHorizontally).widthIn(max = 672.dp).fillMaxWidth(),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = DsSpacing.small, vertical = DsSpacing.xsmall),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DsIconButton(
                    icon = DsIcons.ArrowBack,
                    contentDescription = stringResource(R.string.common_back),
                    onClick = ::back,
                    enabled = editor?.work == null && !state.savingDefault,
                    tint = DsTheme.colors.labelPrimary,
                )
                Text(
                    when {
                        editor?.creating == true -> stringResource(R.string.models_custom)
                        row != null -> row.displayName
                        choosing -> stringResource(R.string.models_default)
                        else -> stringResource(R.string.models_keys_title)
                    },
                    style = DsType.title17,
                    color = DsTheme.colors.labelPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = DsSpacing.small).semantics { heading() },
                )
                if (overview && state.phase == ModelsPhase.Ready && c != null) {
                    if (state.refreshing) {
                        CircularProgressIndicator(
                            Modifier.padding(14.dp).size(20.dp), color = DsTheme.colors.accent, strokeWidth = 2.dp,
                        )
                    } else {
                        DsIconButton(FeatherIcons.RefreshCw, stringResource(R.string.models_refresh), c::load)
                    }
                }
            }

            Column(Modifier.weight(1f).padding(horizontal = DsSpacing.comfortable)) {
                when {
                    unreachable -> Notice(stringResource(R.string.common_offline), warning = true)
                    c == null || state.phase == ModelsPhase.Loading -> Loading()
                    state.phase == ModelsPhase.Unsupported -> Notice(stringResource(R.string.models_unsupported), warning = false)
                    state.phase is ModelsPhase.Failed -> {
                        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(DsSpacing.medium)) {
                            Notice(stringResource(R.string.models_load_failed), warning = true, detail = (state.phase as ModelsPhase.Failed).message)
                            DsButton(stringResource(R.string.common_retry), onClick = c::load, variant = DsButtonVariant.Outline)
                        }
                    }
                    directory == null -> Loading()
                    editor != null && row != null -> key(editor.provider) {
                        ProviderEditor(row, state, c, hostLabel)
                    }
                    editor != null -> Notice(stringResource(R.string.models_conflict), warning = true)
                    choosing -> DefaultModelPicker(directory, state, c, onCancel = ::back) {
                        haptics.confirm()
                        picking = false
                    }
                    else -> ProviderList(
                        directory,
                        state,
                        c,
                        list,
                        query,
                        onQuery = { query = it },
                        onPick = { picking = true },
                        accountStatus = accountStatus,
                        canSignInOnPhone = canSignInOnPhone,
                        onOpenAccount = onOpenAccount,
                    )
                }
            }
        }
        DsToastHost(toast, modifier = Modifier.fillMaxWidth())
    }
}

/** Primary action stays within reach even when the form is long or the keyboard is open. */
@Composable
internal fun SaveBar(saving: Boolean, enabled: Boolean, busy: Boolean, onCancel: () -> Unit, onSave: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        HorizontalDivider(color = DsTheme.colors.borderL1)
        Row(
            Modifier.fillMaxWidth().padding(vertical = DsSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
        ) {
            DsButton(
                stringResource(R.string.common_cancel),
                onClick = onCancel,
                enabled = !busy,
                variant = DsButtonVariant.Outline,
                allowWrap = true,
                modifier = Modifier.weight(1f).heightIn(min = DsSpacing.touchTarget),
            )
            DsButton(
                stringResource(if (saving) R.string.models_saving else R.string.models_save),
                onClick = onSave,
                enabled = enabled,
                variant = DsButtonVariant.Info,
                allowWrap = true,
                modifier = Modifier.weight(1f).heightIn(min = DsSpacing.touchTarget),
            )
        }
    }
}

@Composable
private fun noticeText(notice: ModelsNotice): String = when (notice) {
    is ModelsNotice.Saved -> stringResource(if (notice.restartNeeded) R.string.models_saved_restart else R.string.models_saved, notice.displayName)
    is ModelsNotice.KeyRemoved -> stringResource(R.string.models_key_removed, notice.displayName)
    is ModelsNotice.ProviderRemoved -> stringResource(R.string.models_provider_removed, notice.displayName)
}

/** The open provider's key field, address, buttons and last result. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProviderEditor(row: ProviderRow, state: ModelsState, controller: ModelsController, hostLabel: String) {
    val colors = DsTheme.colors
    val haptics = rememberDsHaptics()
    val editor = state.editor ?: return
    // The key's only home: this composition. Not saveable on purpose; it is gone with the editor.
    var key by remember(editor.provider) { mutableStateOf("") }
    var shown by remember(editor.provider) { mutableStateOf(false) }
    var endpointOpen by remember(editor.provider) { mutableStateOf(row.baseUrl != null || editor.creating) }
    var confirmRemoveKey by remember { mutableStateOf(false) }
    var confirmRemoveProvider by remember { mutableStateOf(false) }
    DisposableEffect(editor.provider) { onDispose { key = "" } }
    val focus = LocalFocusManager.current
    val busy = editor.work != null
    val locked = busy || editor.result == EditorResult.Conflict
    val editable = !locked && !editor.profileCommitted && state.directory?.writable == true
    val problem = keyProblemOf(key)
    val canSave = controller.canSave(key)
    val credentialsUnknown = state.directory?.credentialError != null
    fun save() {
        if (!controller.canSave(key)) return
        focus.clearFocus()
        shown = false
        controller.save(key)
    }
    LaunchedEffect(editor.result) {
        when (editor.result) {
            is EditorResult.Failed, EditorResult.Conflict -> haptics.reject()
            is EditorResult.Checked -> haptics.confirm()
            null -> Unit
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = DsSpacing.small),
            verticalArrangement = Arrangement.spacedBy(DsSpacing.medium),
        ) {
            if (!editor.creating) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = DsSpacing.tiny),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpacing.medium),
                ) {
                    ProviderMark(row.displayName, row.provider, tone = providerMarkTone(row, credentialsUnknown))
                    Column(Modifier.weight(1f)) {
                        if (row.provider != row.displayName) {
                            Text(technicalDisplay(row.provider), style = DsType.mono13, color = colors.labelSecondary)
                        }
                        ProviderStatusLine(row, credentialsUnknown)
                    }
                }
                row.error?.let { Notice(stringResource(R.string.models_provider_error, it), warning = true) }
            }
            if (state.cleartext) Notice(stringResource(R.string.models_cleartext_plate), warning = true)
            if (state.directory?.writable == false) Notice(stringResource(R.string.models_read_only), warning = false)
            if (editor.creating || row.declared && row.family == ProviderFamily.PiAi) {
                ProviderIdentity(editor, editable, controller)
            }
            if (editor.profileCommitted && !busy) Notice(stringResource(R.string.models_key_retry), warning = true)

            if (row.keylessNativeAuth) {
                Notice(stringResource(R.string.models_keyless_oauth), warning = false)
            } else if (!row.keyWritable) {
                Notice(stringResource(R.string.models_key_from_env), warning = false)
            } else {
                val toolbar = LocalTextToolbar.current
                val safeToolbar = remember(toolbar) { NoCopyTextToolbar(toolbar) }
                val clipboard = LocalClipboardManager.current
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = DsShapes.block,
                    color = colors.bgLayer1,
                    border = BorderStroke(1.dp, colors.borderL2),
                ) {
                    Column(
                        Modifier.padding(DsSpacing.comfortable),
                        verticalArrangement = Arrangement.spacedBy(DsSpacing.small),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
                        ) {
                            Text(
                                stringResource(if (row.keyStored) R.string.models_key_replace else R.string.models_key_label),
                                Modifier.weight(1f).semantics { heading() },
                                style = DsType.rowTitle,
                                color = colors.labelPrimary,
                            )
                            DsButton(
                                text = stringResource(R.string.models_key_paste),
                                icon = DsIcons.ContentPaste,
                                onClick = {
                                    clipboard.getText()?.text?.let {
                                        shown = false
                                        key = it.trim()
                                        controller.keyEdited()
                                    }
                                },
                                enabled = !locked,
                                allowWrap = true,
                                variant = DsButtonVariant.Outline,
                                size = DsButtonSize.Small,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            )
                        }
                        val keyLabel = stringResource(R.string.models_key_label)
                        CompositionLocalProvider(LocalTextToolbar provides safeToolbar) {
                            OutlinedTextField(
                                value = key,
                                onValueChange = {
                                    key = it
                                    controller.keyEdited()
                                },
                                modifier = Modifier.fillMaxWidth().semantics { contentDescription = keyLabel },
                                enabled = !locked,
                                singleLine = true,
                                placeholder = {
                                    Text(
                                        stringResource(if (row.keyStored) R.string.models_key_placeholder_saved else R.string.models_key_placeholder),
                                        style = DsType.body15,
                                        color = colors.labelSecondary,
                                    )
                                },
                                isError = problem != null,
                                visualTransformation = if (shown) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    autoCorrectEnabled = false,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(onDone = { if (canSave) save() else focus.clearFocus() }),
                                trailingIcon = {
                                    DsIconButton(
                                        icon = if (shown) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = stringResource(if (shown) R.string.models_key_hide else R.string.models_key_show),
                                        onClick = { shown = !shown },
                                        enabled = !locked,
                                    )
                                },
                                shape = DsShapes.control,
                                textStyle = DsType.mono13.copy(color = colors.labelPrimary),
                                colors = fieldColors(),
                            )
                        }
                        problem?.let {
                            Text(
                                stringResource(if (it == KeyProblem.Blank) R.string.models_key_blank else R.string.models_key_format),
                                style = DsType.small13,
                                color = colors.error,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(DsSpacing.xsmall),
                        ) {
                            Icon(DsIcons.Shield, null, Modifier.padding(top = 2.dp).size(15.dp), tint = colors.labelSecondary)
                            Text(stringResource(R.string.models_intro), style = DsType.small13, color = colors.labelSecondary)
                        }
                        if (!row.keyStored && row.nativeAuthEnv.isNotEmpty()) {
                            Text(
                                stringResource(R.string.models_native_auth_env, technicalDisplay(row.nativeAuthEnv.joinToString(", "))),
                                style = DsType.small13,
                                color = colors.labelSecondary,
                            )
                        }
                    }
                }
            }

            if (!editor.profileCommitted && row.family != ProviderFamily.Other) {
                val custom = editor.creating || row.declared && row.family == ProviderFamily.PiAi
                val endpointField: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
                        OutlinedTextField(
                            value = editor.baseUrlDraft,
                            onValueChange = controller::setBaseUrl,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = editable,
                            singleLine = true,
                            label = { Text(stringResource(R.string.models_endpoint_label)) },
                            placeholder = {
                                Text(
                                    row.defaultBaseUrl ?: "https://",
                                    style = DsType.body15,
                                    color = colors.labelCaption,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            isError = !baseUrlLooksValid(editor.baseUrlDraft),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                autoCorrectEnabled = false,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                            shape = DsShapes.control,
                            textStyle = DsType.mono13.copy(color = colors.labelPrimary),
                            colors = fieldColors(),
                        )
                        if (!row.declared || !baseUrlLooksValid(editor.baseUrlDraft)) {
                            Text(
                                if (!baseUrlLooksValid(editor.baseUrlDraft)) stringResource(R.string.models_endpoint_invalid)
                                else row.defaultBaseUrl?.let { stringResource(R.string.models_endpoint_default, technicalDisplay(it)) }
                                    ?: row.baseUrlEnv.takeIf { it.isNotEmpty() }?.let {
                                        stringResource(R.string.models_endpoint_env, technicalDisplay(it.joinToString(", ")))
                                    }
                                    ?: stringResource(R.string.models_endpoint_hint),
                                style = DsType.small13,
                                color = if (!baseUrlLooksValid(editor.baseUrlDraft)) colors.error else colors.labelSecondary,
                            )
                        }
                        if (editor.baseUrlDraft.trim().startsWith("http://", ignoreCase = true)) {
                            Notice(stringResource(R.string.models_plain_provider), warning = true)
                        }
                    }
                }
                if (custom) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = DsShapes.block,
                        color = colors.bgLayer1,
                        border = BorderStroke(1.dp, colors.borderL2),
                    ) {
                        Column(Modifier.padding(DsSpacing.comfortable)) {
                            endpointField()
                        }
                    }
                } else {
                    SettingsDisclosureCard(
                        title = stringResource(R.string.models_endpoint_label),
                        icon = FeatherIcons.Globe,
                        expanded = endpointOpen,
                        detail = if (endpointOpen) null else editor.baseUrlDraft.ifBlank { row.defaultBaseUrl },
                        onToggle = { endpointOpen = !endpointOpen },
                    ) {
                        endpointField()
                    }
                }
                ModelListEditor(
                    editor,
                    editable,
                    controller,
                    canDiscover = controller.canCheck() && problem == null && !busy,
                    onDiscover = { focus.clearFocus(); shown = false; controller.check(key) },
                )
                RetryEditor(editor.profile, editable, controller)
            }
            val removeKey = row.keyStored && row.keyWritable
            val removeProvider = row.removable && state.directory?.writable == true
            if (!editor.profileCommitted && (removeKey || removeProvider)) {
                HorizontalDivider(Modifier.padding(top = DsSpacing.small), color = colors.borderL2)
                val removing = editor.work == EditorWork.Removing
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
                    verticalArrangement = Arrangement.spacedBy(DsSpacing.small),
                ) {
                    if (removeKey) DsButton(
                        text = stringResource(if (removing) R.string.models_removing else R.string.models_remove_key),
                        onClick = { focus.clearFocus(); shown = false; confirmRemoveKey = true },
                        enabled = !locked,
                        variant = DsButtonVariant.Danger,
                        allowWrap = true,
                        modifier = Modifier.heightIn(min = DsSpacing.touchTarget),
                    )
                    if (removeProvider) DsButton(
                        text = stringResource(if (removing) R.string.models_removing else R.string.models_remove_provider),
                        onClick = { focus.clearFocus(); shown = false; confirmRemoveProvider = true },
                        enabled = !locked,
                        variant = DsButtonVariant.Danger,
                        allowWrap = true,
                        modifier = Modifier.heightIn(min = DsSpacing.touchTarget),
                    )
                }
            }
        }
        Column(
            Modifier.heightIn(max = 100.dp).verticalScroll(rememberScrollState()).padding(bottom = DsSpacing.tiny),
        ) {
            if (editor.result == null && !busy && problem == null) {
                val profileProblem = state.problem(key.isNotBlank())?.takeUnless {
                    it == ProfileProblem.Route && editor.profile.route.isBlank()
                }
                if (profileProblem != null) {
                    val incompleteOnly = editor.creating && (
                        (profileProblem == ProfileProblem.Endpoint && editor.baseUrlDraft.isBlank()) ||
                            (profileProblem == ProfileProblem.MissingModel && editor.profile.models.isEmpty())
                        )
                    ProfileError(profileProblem, warning = !incompleteOnly)
                }
            }
            EditorResultLine(editor.result, editor.work)
        }
        SaveBar(editor.work == EditorWork.Saving, canSave, busy, controller::close, ::save)
    }

    if (editor.askCleartext != null) {
        DsDialog(
            title = stringResource(R.string.models_cleartext_title), onDismiss = { controller.answerCleartext(send = false, key = "") },
            body = {
                Text(stringResource(R.string.models_cleartext_body, technicalDisplay(hostLabel)), style = DsType.std14, color = colors.labelSecondary)
            },
            actions = {
                DialogButtons(
                    dismiss = stringResource(R.string.common_cancel),
                    confirm = stringResource(R.string.models_cleartext_send),
                    danger = true,
                    onDismiss = { controller.answerCleartext(send = false, key = "") },
                    onConfirm = {
                        haptics.tap()
                        controller.answerCleartext(send = true, key = key)
                    },
                )
            },
        )
    }
    if (confirmRemoveKey) {
        DsDialog(
            title = stringResource(R.string.models_remove_key_title, row.displayName), onDismiss = { confirmRemoveKey = false },
            body = {
                Text(stringResource(R.string.models_remove_key_body, row.displayName), style = DsType.std14, color = colors.labelSecondary)
            },
            actions = {
                DialogButtons(
                    dismiss = stringResource(R.string.common_cancel),
                    confirm = stringResource(R.string.models_remove_key),
                    danger = true,
                    onDismiss = { confirmRemoveKey = false },
                    onConfirm = {
                        confirmRemoveKey = false
                        haptics.reject()
                        controller.removeKey()
                    },
                )
            },
        )
    }
    if (confirmRemoveProvider) {
        DsDialog(
            title = stringResource(R.string.models_remove_provider_title, row.displayName), onDismiss = { confirmRemoveProvider = false },
            body = {
                Text(stringResource(R.string.models_remove_provider_body), style = DsType.std14, color = colors.labelSecondary)
            },
            actions = {
                DialogButtons(
                    dismiss = stringResource(R.string.common_cancel),
                    confirm = stringResource(R.string.models_remove_provider),
                    danger = true,
                    onDismiss = { confirmRemoveProvider = false },
                    onConfirm = {
                        confirmRemoveProvider = false
                        haptics.reject()
                        controller.removeProvider()
                    },
                )
            },
        )
    }
}

@Composable
private fun EditorResultLine(result: EditorResult?, work: EditorWork?) {
    val colors = DsTheme.colors
    val text = when (result) {
        null -> null
        is EditorResult.Checked -> if (result.count == 0) stringResource(R.string.models_check_none) else stringResource(R.string.models_check_found, result.count)
        is EditorResult.Failed -> stringResource(R.string.models_failed, result.message)
        EditorResult.Conflict -> stringResource(R.string.models_conflict)
    }
    if (work != null && result == null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(14.dp), color = colors.accent, strokeWidth = 2.dp)
        }
    }
    if (text != null) {
        Text(
            text,
            style = DsType.small13,
            color = if (result is EditorResult.Checked) colors.success else colors.error,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
internal fun fieldColors() = DsTheme.colors.let { colors ->
    OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.bgLayer2,
        unfocusedContainerColor = colors.bgLayer2,
        disabledContainerColor = colors.bgLayer1,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.borderL2,
        disabledBorderColor = colors.borderL1,
        cursorColor = colors.accent,
        focusedTextColor = colors.labelPrimary,
        unfocusedTextColor = colors.labelPrimary,
        focusedLabelColor = colors.accent,
        unfocusedLabelColor = colors.labelSecondary,
        errorBorderColor = colors.error,
        errorLabelColor = colors.error,
        errorContainerColor = colors.bgLayer2,
    )
}

@Composable
private fun Loading() {
    val colors = DsTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = DsSpacing.medium)) {
        CircularProgressIndicator(Modifier.size(16.dp), color = colors.accent, strokeWidth = 2.dp)
        Spacer(Modifier.width(DsSpacing.small))
        Text(stringResource(R.string.common_loading), style = DsType.std14, color = colors.labelTertiary)
    }
}

/** A plate of information; amber when it asks for care. */
@Composable
internal fun Notice(text: String, warning: Boolean, detail: String? = null) {
    val colors = DsTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = DsShapes.buttonLarge,
        color = if (warning) colors.warnTertiary else colors.bgLayer1,
        border = BorderStroke(1.dp, if (warning) colors.warnBorder else colors.borderL2),
    ) {
        Row(Modifier.padding(DsSpacing.medium), verticalAlignment = Alignment.Top) {
            if (warning) {
                Icon(DsIcons.Warning, contentDescription = null, tint = colors.warnLabel, modifier = Modifier.padding(top = 2.dp).size(16.dp))
                Spacer(Modifier.width(DsSpacing.small))
            }
            Column(verticalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
                Text(text, style = DsType.small13, color = if (warning) colors.warnLabel else colors.labelSecondary)
                detail?.let { Text(technicalDisplay(it), style = DsType.small13, color = colors.labelSecondary) }
            }
        }
    }
}
