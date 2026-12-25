package com.labteto.dshmobile.ui.screens.models

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.labteto.dshmobile.R
import com.labteto.dshmobile.models.ACCOUNT_PROVIDER
import com.labteto.dshmobile.models.AccountStatus
import com.labteto.dshmobile.models.DEFAULT_MODEL
import com.labteto.dshmobile.models.ModelsController
import com.labteto.dshmobile.models.ModelsState
import com.labteto.dshmobile.models.ProviderDirectory
import com.labteto.dshmobile.models.ProviderRow
import com.labteto.dshmobile.models.ProviderStatus
import com.labteto.dshmobile.models.canSignIn
import com.labteto.dshmobile.models.status
import com.labteto.dshmobile.ui.components.DsButton
import com.labteto.dshmobile.ui.components.DsButtonVariant
import com.labteto.dshmobile.ui.components.DsIcons
import com.labteto.dshmobile.ui.components.DsSearchField
import com.labteto.dshmobile.ui.components.FeatherIcons
import com.labteto.dshmobile.ui.components.StateDot
import com.labteto.dshmobile.ui.components.StateDotState
import com.labteto.dshmobile.ui.components.clickable
import com.labteto.dshmobile.ui.components.rememberDsHaptics
import com.labteto.dshmobile.ui.theme.DsShapes
import com.labteto.dshmobile.ui.theme.DsSpacing
import com.labteto.dshmobile.ui.theme.DsTheme
import com.labteto.dshmobile.ui.theme.DsType
import kotlinx.serialization.json.JsonObject

private val ProviderRow.canOpen get() = !isAccount && settingsNs.isNotEmpty()

@Composable
internal fun ProviderList(
    directory: ProviderDirectory,
    state: ModelsState,
    controller: ModelsController,
    list: LazyListState,
    query: String,
    onQuery: (String) -> Unit,
    onPick: () -> Unit,
    accountStatus: AccountStatus = AccountStatus.Unknown,
    canSignInOnPhone: Boolean = false,
    onOpenAccount: ((autoStart: Boolean) -> Unit)? = null,
) {
    val colors = DsTheme.colors
    val haptics = rememberDsHaptics()
    val enabled = !state.refreshing
    val custom = directory.writable && directory.customProtocols.isNotEmpty()
    val (yours, addable) = remember(directory, query) {
        val term = query.trim()
        directory.rows.filter {
            it.displayName.contains(term, ignoreCase = true) || it.provider.contains(term, ignoreCase = true)
        }.partition { !it.dormant }
    }
    val searching = query.isNotBlank()
    val showDefault = directory.catalog != null && DEFAULT_MODEL in directory.namespaces
    val showAccountSignIn = canSignInOnPhone && onOpenAccount != null && accountStatus.canSignIn &&
        directory.rows.none { it.isAccount } && !searching
    LazyColumn(state = list, contentPadding = PaddingValues(bottom = DsSpacing.xlarge)) {
        if (showDefault) item(key = "default") {
            DefaultSummary(directory, enabled, onPick, controller::open)
        }
        if (showAccountSignIn) item(key = "deepseek-account-signin") {
            AccountSignInCard(
                signingIn = accountStatus == AccountStatus.SigningIn,
                enabled = enabled,
                onClick = { onOpenAccount(accountStatus == AccountStatus.SignedOut) },
            )
        }
        if (state.cleartext || !directory.writable || state.refreshError != null ||
            directory.catalogError != null || directory.credentialError != null
        ) item(key = "notices") {
            Column(
                Modifier.padding(top = DsSpacing.medium),
                verticalArrangement = Arrangement.spacedBy(DsSpacing.small),
            ) {
                if (state.cleartext) Notice(stringResource(R.string.models_cleartext_plate), warning = true)
                if (!directory.writable) Notice(stringResource(R.string.models_read_only), warning = false)
                state.refreshError?.let { Notice(it, warning = true) }
                directory.catalogError?.let { Notice(it, warning = true) }
                directory.credentialError?.let { Notice(stringResource(R.string.models_credentials_unknown), warning = true, detail = it) }
            }
        }
        if (directory.rows.size > 5 || query.isNotEmpty()) stickyHeader(key = "search") {
            DsSearchField(
                query,
                {
                    onQuery(it)
                    // A pinned field may be above a long scrolled list. Show the first result on each edit.
                    val searchIndex = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "search" }?.index
                    if (searchIndex != null) list.requestScrollToItem(searchIndex)
                },
                stringResource(R.string.models_search_providers),
                modifier = Modifier.background(colors.bgBase).padding(top = DsSpacing.medium, bottom = DsSpacing.tiny),
            )
        }
        if (yours.isNotEmpty()) {
            item(key = "configured") { ListHeading(stringResource(R.string.models_section_yours)) }
            itemsIndexed(yours, key = { _, row -> "provider/" + row.provider }) { index, row ->
                ProviderItem(
                    row = row,
                    index = index,
                    count = yours.size,
                    enabled = enabled,
                    credentialsUnknown = directory.credentialError != null,
                    onOpen = controller::open,
                    onOpenAccount = onOpenAccount,
                )
            }
        }
        if (yours.isEmpty() && addable.isEmpty() && !showAccountSignIn) item {
            Text(
                stringResource(if (searching) R.string.models_no_providers else R.string.models_empty),
                Modifier.padding(vertical = DsSpacing.comfortable), style = DsType.body15, color = colors.labelSecondary,
            )
        }
        val showCustom = custom && (!searching || addable.isEmpty())
        if (addable.isNotEmpty() || showCustom) {
            item(key = "available") { ListHeading(stringResource(R.string.models_section_add)) }
            val offset = if (showCustom) 1 else 0
            if (showCustom) item(key = "custom") {
                Row(
                    Modifier.groupRow(0, addable.size + 1)
                        .clickable(enabled = enabled, role = Role.Button) { haptics.tap(); controller.createProvider() }
                        .padding(horizontal = DsSpacing.comfortable, vertical = DsSpacing.medium),
                    horizontalArrangement = Arrangement.spacedBy(DsSpacing.medium),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(36.dp)
                            .clip(DsShapes.control)
                            .background(colors.accentTertiary)
                            .border(1.dp, colors.accentBorder, DsShapes.control),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(FeatherIcons.Server, null, Modifier.size(18.dp), tint = colors.accent)
                    }
                    Text(stringResource(R.string.models_custom), Modifier.weight(1f), style = DsType.rowTitle, color = colors.labelPrimary)
                    Icon(DsIcons.Add, null, Modifier.size(20.dp), tint = colors.accent)
                }
            }
            itemsIndexed(addable, key = { _, row -> "provider/" + row.provider }) { index, row ->
                ProviderItem(
                    row = row,
                    index = index + offset,
                    count = addable.size + offset,
                    enabled = enabled,
                    credentialsUnknown = directory.credentialError != null,
                    onOpen = controller::open,
                    onOpenAccount = onOpenAccount,
                )
            }
        }
    }
}

/** One-tap DeepSeek account sign-in card on loopback harnesses, matching the desktop app. */
@Composable
private fun AccountSignInCard(
    signingIn: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = DsTheme.colors
    val haptics = rememberDsHaptics()
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = DsSpacing.medium),
        shape = DsShapes.block,
        color = colors.bgLayer1,
        border = BorderStroke(1.dp, colors.accentBorder),
    ) {
        Column(
            Modifier.padding(DsSpacing.comfortable),
            verticalArrangement = Arrangement.spacedBy(DsSpacing.medium),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DsSpacing.medium),
            ) {
                ProviderMark(
                    displayName = "DeepSeek",
                    providerId = ACCOUNT_PROVIDER,
                    tone = ProviderMarkTone.Accent,
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
                    Text(
                        stringResource(R.string.acct_name_fallback),
                        style = DsType.base16Strong,
                        color = colors.labelPrimary,
                    )
                    if (signingIn) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DsSpacing.xsmall),
                        ) {
                            StateDot(StateDotState.Running, size = 7.dp)
                            Text(
                                stringResource(R.string.acct_progress_title),
                                style = DsType.small13Strong,
                                color = colors.accent,
                            )
                        }
                    } else {
                        Text(
                            stringResource(R.string.acct_signed_out_body),
                            style = DsType.small13,
                            color = colors.labelSecondary,
                        )
                    }
                }
            }
            DsButton(
                text = stringResource(if (signingIn) R.string.acct_title else R.string.acct_sign_in_deepseek),
                onClick = {
                    haptics.tap()
                    onClick()
                },
                enabled = enabled,
                variant = DsButtonVariant.Primary,
                allowWrap = true,
            )
        }
    }
}

@Composable
internal fun ListHeading(text: String) {
    Text(
        text.uppercase(),
        Modifier.padding(top = DsSpacing.large, bottom = DsSpacing.small, start = DsSpacing.tiny).semantics { heading() },
        style = DsType.label12,
        color = DsTheme.colors.labelTertiary,
    )
}

/**
 * Round and outline only the perimeter of a lazily-composed group so individual rows stay lazy
 * while keeping the 1dp hairline border that separates cards on the light Paper canvas.
 */
@Composable
internal fun Modifier.groupRow(
    index: Int,
    count: Int,
    background: Color = DsTheme.colors.bgLayer1,
    borderColor: Color = DsTheme.colors.borderL2,
): Modifier {
    val flat = CornerSize(0.dp)
    val radius = 18.dp
    val first = index == 0
    val last = index == count - 1
    val top = if (first) DsShapes.block.topStart else flat
    val bottom = if (last) DsShapes.block.bottomStart else flat
    val shape = RoundedCornerShape(top, top, bottom, bottom)
    if (first && last) {
        return fillMaxWidth().clip(DsShapes.block).background(background).border(1.dp, borderColor, DsShapes.block)
    }
    return fillMaxWidth()
        .clip(shape)
        .background(background)
        .drawWithContent {
            drawContent()
            val strokePx = 1.dp.toPx()
            val half = strokePx / 2f
            val r = minOf(radius.toPx() - half, size.height - half, size.width / 2f - half).coerceAtLeast(0f)
            val stroke = Stroke(width = strokePx)
            when {
                first -> {
                    val path = Path().apply {
                        moveTo(half, size.height)
                        lineTo(half, half + r)
                        if (r > 0f) arcTo(Rect(half, half, half + 2 * r, half + 2 * r), 180f, 90f, false)
                        lineTo(size.width - half - r, half)
                        if (r > 0f) arcTo(Rect(size.width - half - 2 * r, half, size.width - half, half + 2 * r), 270f, 90f, false)
                        lineTo(size.width - half, size.height)
                    }
                    drawPath(path, borderColor, style = stroke)
                }
                last -> {
                    val path = Path().apply {
                        moveTo(half, 0f)
                        lineTo(half, size.height - half - r)
                        if (r > 0f) arcTo(Rect(half, size.height - half - 2 * r, half + 2 * r, size.height - half), 180f, -90f, false)
                        lineTo(size.width - half - r, size.height - half)
                        if (r > 0f) arcTo(Rect(size.width - half - 2 * r, size.height - half - 2 * r, size.width - half, size.height - half), 90f, -90f, false)
                        lineTo(size.width - half, 0f)
                    }
                    drawPath(path, borderColor, style = stroke)
                }
                else -> {
                    drawLine(borderColor, Offset(half, 0f), Offset(half, size.height), strokeWidth = strokePx)
                    drawLine(borderColor, Offset(size.width - half, 0f), Offset(size.width - half, size.height), strokeWidth = strokePx)
                }
            }
        }
}

internal enum class ProviderMarkTone { Accent, Warning, Muted }

internal fun providerMarkTone(row: ProviderRow, credentialsUnknown: Boolean): ProviderMarkTone {
    val unknown = credentialsUnknown && row.credential == null && row.apiKeyEnv != null
    return when {
        row.dormant || unknown -> ProviderMarkTone.Muted
        row.usable -> ProviderMarkTone.Accent
        else -> ProviderMarkTone.Warning
    }
}

@Composable
private fun ProviderItem(
    row: ProviderRow,
    index: Int,
    count: Int,
    enabled: Boolean,
    credentialsUnknown: Boolean,
    onOpen: (String) -> Unit,
    onOpenAccount: ((autoStart: Boolean) -> Unit)? = null,
) {
    val colors = DsTheme.colors
    val haptics = rememberDsHaptics()
    val openable = row.canOpen || (row.isAccount && onOpenAccount != null)
    Column(Modifier.groupRow(index, count)) {
        if (index > 0) HorizontalDivider(Modifier.padding(start = 64.dp, end = 1.dp), color = colors.borderL1)
        Row(
            Modifier.fillMaxWidth().then(
                if (!openable) Modifier.semantics(mergeDescendants = true) {}
                else Modifier.clickable(enabled, role = Role.Button) {
                    haptics.tap()
                    if (row.isAccount) onOpenAccount?.invoke(false) else onOpen(row.provider)
                }
            ).padding(horizontal = DsSpacing.comfortable, vertical = DsSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DsSpacing.medium),
        ) {
            ProviderMark(row.displayName, row.provider, tone = providerMarkTone(row, credentialsUnknown))
            Column(Modifier.weight(1f)) {
                Text(row.displayName, style = DsType.base16Strong, color = colors.labelPrimary)
                if (!row.dormant) ProviderStatusLine(row, credentialsUnknown)
                row.error?.let { Text(stringResource(R.string.models_provider_error, it), style = DsType.small13, color = colors.warnText) }
            }
            if (openable) Icon(
                if (row.dormant) DsIcons.Add else DsIcons.ChevronRight, null, Modifier.size(20.dp),
                tint = if (row.dormant) colors.accent else colors.labelSecondary,
            )
        }
    }
}

@Composable
internal fun ProviderStatusLine(row: ProviderRow, credentialsUnknown: Boolean) {
    val colors = DsTheme.colors
    val unknown = credentialsUnknown && row.credential == null && row.apiKeyEnv != null
    val status = row.status
    val label = when {
        unknown -> R.string.models_key_unknown
        status == ProviderStatus.Ready -> R.string.models_status_ready
        status == ProviderStatus.SignedIn -> R.string.models_status_signed_in
        status == ProviderStatus.NeedsKey -> R.string.models_status_needs_key
        status == ProviderStatus.NotActive -> R.string.models_status_not_active
        else -> R.string.models_status_not_set_up
    }
    val tint = when {
        unknown || status == ProviderStatus.NotSetUp -> colors.labelSecondary
        row.usable -> colors.success
        else -> colors.warnLabel
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
        if (row.usable && !unknown) {
            Icon(DsIcons.Check, null, Modifier.size(15.dp), tint = tint)
        } else if (!unknown && status != ProviderStatus.NotSetUp) {
            StateDot(StateDotState.Warning, size = 7.dp)
        }
        val saved = row.keyStored && row.keyWritable
        Text(
            stringResource(label) + if (saved) " · " + stringResource(R.string.models_key_saved_short) else "",
            style = DsType.small13Strong, color = tint,
        )
    }
}

/**
 * Derive a compact 1–2 character monogram from the provider name (e.g. "DeepSeek" -> "DS",
 * "OpenAI" -> "OA", "Amazon Bedrock" -> "AB", "Anthropic" -> "AN").
 */
internal fun providerMonogram(displayName: String, providerId: String): String {
    val source = displayName.trim().ifEmpty { providerId.trim() }
    if (source.isEmpty()) return "?"
    val words = source.split(Regex("[\\s\\-_./]+")).filter { it.isNotBlank() }
    val firstChar = words.firstOrNull()?.firstOrNull { it.isLetterOrDigit() } ?: source.first()
    val twoCharScript = firstChar.code in 0x0030..0x024F || firstChar.code in 0x0370..0x04FF
    if (!twoCharScript) return firstChar.toString()
    if (words.size >= 2) {
        val a = words[0].firstOrNull { it.isLetterOrDigit() }
        val b = words[1].firstOrNull { it.isLetterOrDigit() }
        if (a != null && b != null) return "${a.uppercaseChar()}${b.uppercaseChar()}"
    }
    val word = words.firstOrNull().orEmpty().filter { it.isLetterOrDigit() }
    if (word.length <= 2) return word.uppercase()
    // Respect internal uppercase transitions like DeepSeek -> DS, OpenAI -> OA, OpenRouter -> OR, xAI -> XA.
    val secondUpper = word.drop(1).indexOfFirst { it.isUpperCase() }
    return if (secondUpper >= 0) {
        "${word.first().uppercaseChar()}${word[secondUpper + 1].uppercaseChar()}"
    } else {
        word.take(2).uppercase()
    }
}

/** A provider keeps the same monogram badge across the directory, model picker and key editor. */
@Composable
internal fun ProviderMark(
    displayName: String,
    providerId: String = displayName,
    tone: ProviderMarkTone = ProviderMarkTone.Accent,
    size: Dp = 36.dp,
) {
    val colors = DsTheme.colors
    val density = LocalDensity.current
    val badgeScale = density.fontScale.coerceIn(1f, 1.2f)
    val scaledSize = size * badgeScale
    val (fill, stroke, ink) = when (tone) {
        ProviderMarkTone.Accent -> Triple(colors.accentTertiary, colors.accentBorder, colors.accent)
        ProviderMarkTone.Warning -> Triple(colors.warnTertiary, colors.warnBorder, colors.warnLabel)
        ProviderMarkTone.Muted -> Triple(colors.bgLayer2, colors.borderL2, colors.labelSecondary)
    }
    val monogram = remember(displayName, providerId) { providerMonogram(displayName, providerId) }
    val shape = if (size >= 32.dp) DsShapes.control else RoundedCornerShape(8.dp)
    val fontSize = with(density) { ((if (size >= 32.dp) 13.dp else 10.dp) * badgeScale).toSp() }
    Box(
        modifier = Modifier
            .size(scaledSize)
            .clip(shape)
            .background(fill)
            .border(1.dp, stroke, shape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            monogram,
            style = DsType.mono13.copy(fontSize = fontSize, lineHeight = fontSize, fontWeight = FontWeight.SemiBold),
            color = ink,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun DefaultSummary(directory: ProviderDirectory, enabled: Boolean, onPick: () -> Unit, onOpen: (String) -> Unit) {
    val colors = DsTheme.colors
    val haptics = rememberDsHaptics()
    val fontScale = LocalDensity.current.fontScale
    val catalog = directory.catalog ?: return
    val current = catalog.default
    val group = catalog.groups.firstOrNull { it.id == current.provider }
    val model = group?.models?.firstOrNull { it.id == current.model }
    val provider = directory.rows.firstOrNull { it.provider == current.provider }
    val effort = current.reasoningEffort?.let { id -> model?.reasoning?.efforts?.find { it.id == id }?.name ?: id }
    val canChoose = directory.writable && (catalog.groups.any { it.models.isNotEmpty() } ||
        (directory.namespaces[DEFAULT_MODEL]?.user as? JsonObject)?.isNotEmpty() == true)
    val needsKey = provider?.status == ProviderStatus.NeedsKey && provider.canOpen && provider.keyWritable &&
        directory.credentialError == null
    val setup = needsKey && !canChoose
    val action = when {
        setup -> stringResource(R.string.models_key_add)
        canChoose -> stringResource(R.string.models_choose)
        else -> null
    }
    val border = if (setup) colors.warnBorder else colors.accentBorder
    val wash = if (setup) colors.warnTertiary else colors.accentTertiary
    val actionTint = if (setup) colors.warnLabel else colors.accent
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val gradientStops = if (rtl) listOf(wash, colors.bgLayer1) else listOf(colors.bgLayer1, wash)
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = DsSpacing.small),
        shape = DsShapes.block, color = colors.bgLayer1, border = BorderStroke(1.dp, border),
    ) {
        BoxWithConstraints(
            Modifier.background(Brush.horizontalGradient(gradientStops))
                .then(if (action == null) Modifier else Modifier.clickable(enabled, role = Role.Button) {
                    haptics.tap()
                    if (setup) onOpen(current.provider) else onPick()
                }),
        ) {
            val compact = maxWidth < 300.dp || fontScale > 1.25f
            Column(Modifier.fillMaxWidth().padding(DsSpacing.large)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DsSpacing.small),
                ) {
                    Text(
                        stringResource(R.string.models_default).uppercase(),
                        Modifier.weight(1f),
                        style = DsType.label12,
                        color = colors.labelSecondary,
                    )
                    if (compact) ModelStack(size = 24.dp, tint = actionTint)
                }
                Spacer(Modifier.size(DsSpacing.tiny))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = if (compact) 0.dp else DsSpacing.medium)) {
                        Text(
                            model?.name ?: current.model,
                            style = DsType.large20,
                            color = colors.labelPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            Modifier.padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DsSpacing.xsmall),
                        ) {
                            if (setup) StateDot(StateDotState.Warning, size = 7.dp)
                            Text(
                                listOfNotNull(group?.name ?: provider?.displayName ?: current.provider, effort).joinToString(" · "),
                                style = DsType.std14,
                                color = colors.labelSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (!compact) ModelStack(size = 60.dp, tint = actionTint)
                }
                if (model == null && !setup) {
                    Text(
                        stringResource(R.string.models_default_unavailable),
                        Modifier.padding(top = DsSpacing.xsmall),
                        style = DsType.small13,
                        color = colors.warnLabel,
                    )
                }
                if (action != null) Row(
                    Modifier.padding(top = DsSpacing.medium), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(action, Modifier.weight(1f, fill = false), style = DsType.rowTitle, color = actionTint)
                    Spacer(Modifier.width(DsSpacing.tiny))
                    Icon(DsIcons.ChevronRight, null, Modifier.size(18.dp), tint = actionTint)
                }
            }
        }
    }
}

/** An exploded view of the three layers of a chat default — provider, model and effort. */
@Composable
private fun ModelStack(size: Dp = 60.dp, tint: Color = DsTheme.colors.accent) {
    val colors = DsTheme.colors
    val showDots = size >= 40.dp
    Canvas(Modifier.size(size)) {
        val unit = this.size.width / 68f
        val strokeWidth = if (showDots) 2f * unit else 3.2f * unit
        for (layer in 2 downTo 0) {
            val top = (5 + layer * 13) * unit
            val path = Path().apply {
                moveTo(34 * unit, top)
                lineTo(64 * unit, top + 15 * unit)
                lineTo(34 * unit, top + 30 * unit)
                lineTo(4 * unit, top + 15 * unit)
                close()
            }
            drawPath(path, colors.bgLayer1)
            drawPath(path, tint.copy(alpha = listOf(1f, .42f, .14f)[layer]))
            drawPath(path, tint, style = Stroke(strokeWidth, join = StrokeJoin.Round))
        }
        if (showDots) {
            for (i in -1..1) for (j in -1..1) {
                drawCircle(colors.onAccent, 1.65f * unit, Offset((34 + (i + j) * 7) * unit, (20 + (i - j) * 3.5f) * unit))
            }
        }
    }
}
