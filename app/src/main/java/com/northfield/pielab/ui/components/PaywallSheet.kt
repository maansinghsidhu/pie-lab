@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, ExperimentalMaterial3Api::class)

package com.northfield.pielab.ui.components

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import com.northfield.pielab.BuildConfig
import com.northfield.pielab.R
import com.northfield.pielab.data.billing.BillingUiState
import com.northfield.pielab.data.billing.PieLabProducts
import com.northfield.pielab.domain.AppTier

@Composable
fun PaywallSheet(
    billing: BillingUiState,
    onDismiss: () -> Unit,
    onSelectProduct: (Activity, String) -> Unit,
    onRestorePurchases: () -> Unit,
    onToggleDebugPreview: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    var selectedId by rememberSaveable { mutableStateOf(PieLabProducts.PRO_YEARLY) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .semantics { testTagsAsResourceId = true }
                    .testTag("paywall_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.paywall_title),
                    style = MaterialTheme.typography.headlineMedium,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("btn_close_paywall"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.dialog_cancel),
                    )
                }
            }
            Text(
                text = stringResource(R.string.paywall_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (BuildConfig.DEBUG) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.settings_pro_preview_debug),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier =
                            Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                    )
                    Switch(
                        checked = billing.debugProPreview,
                        onCheckedChange = onToggleDebugPreview,
                        modifier = Modifier.testTag("switch_debug_pro_preview"),
                    )
                }
            }

            if (billing.tier == AppTier.PRO) {
                Text(
                    text = stringResource(R.string.paywall_active),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.testTag("txt_paywall_pro_active"),
                )
            } else if (billing.isPendingPurchase) {
                Text(
                    text = stringResource(R.string.paywall_pending),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }

            PlanOptionCard(
                title = stringResource(R.string.paywall_yearly_title),
                price =
                    billing.productPrices[PieLabProducts.PRO_YEARLY]
                        ?: stringResource(R.string.paywall_yearly_price),
                selected = selectedId == PieLabProducts.PRO_YEARLY,
                tag = "plan_yearly",
                onClick = { selectedId = PieLabProducts.PRO_YEARLY },
            )
            PlanOptionCard(
                title = stringResource(R.string.paywall_monthly_title),
                price =
                    billing.productPrices[PieLabProducts.PRO_MONTHLY]
                        ?: stringResource(R.string.paywall_monthly_price),
                selected = selectedId == PieLabProducts.PRO_MONTHLY,
                tag = "plan_monthly",
                onClick = { selectedId = PieLabProducts.PRO_MONTHLY },
            )
            PlanOptionCard(
                title = stringResource(R.string.paywall_lifetime_title),
                price =
                    billing.productPrices[PieLabProducts.PRO_LIFETIME]
                        ?: stringResource(R.string.paywall_lifetime_price),
                selected = selectedId == PieLabProducts.PRO_LIFETIME,
                tag = "plan_lifetime",
                onClick = { selectedId = PieLabProducts.PRO_LIFETIME },
            )

            billing.statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onRestorePurchases,
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_restore_purchases"),
                ) {
                    Text(stringResource(R.string.paywall_restore))
                }
                Button(
                    onClick = {
                        val activity = context as? Activity
                        if (activity != null) {
                            onSelectProduct(activity, selectedId)
                        }
                    },
                    modifier =
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("btn_subscribe_pro"),
                ) {
                    Text(stringResource(R.string.paywall_subscribe))
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PlanOptionCard(
    title: String,
    price: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        border =
            BorderStroke(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ),
        colors =
            CardDefaults.cardColors(
                containerColor =
                    if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
            ),
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .testTag(tag),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
            )
            Text(text = price, style = MaterialTheme.typography.labelSmall)
        }
    }
}
