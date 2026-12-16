package io.github.mikejhill.activityworkbench.feature.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.mikejhill.activityworkbench.core.domain.LaunchOutcome

/** Shows what a launch did: delivered, a returned result with its extras, or why it failed. */
@Composable
public fun OutcomeCard(
    outcome: LaunchOutcome,
    modifier: Modifier = Modifier,
) {
    val failed = outcome is LaunchOutcome.Failed
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor =
                    if (failed) colors.errorContainer else colors.secondaryContainer,
            ),
    ) {
        SelectionContainer {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(outcome.summary, style = MaterialTheme.typography.titleMedium)
                when (outcome) {
                    is LaunchOutcome.Delivered -> {
                        Text("Android accepted the intent.", style = MaterialTheme.typography.bodySmall)
                    }

                    is LaunchOutcome.Failed -> {
                        Text(outcome.reason.explanation, style = MaterialTheme.typography.bodyMedium)
                        if (outcome.detail.isNotBlank() && outcome.detail != outcome.reason.explanation) {
                            Text(
                                outcome.detail,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }

                    is LaunchOutcome.ResultReturned -> {
                        outcome.data?.let { Text("Data: $it", fontFamily = FontFamily.Monospace) }
                        if (outcome.extras.isEmpty()) {
                            Text("No extras", style = MaterialTheme.typography.bodySmall)
                        } else {
                            outcome.extras.forEach { (key, value) ->
                                Text(
                                    "$key = $value",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
