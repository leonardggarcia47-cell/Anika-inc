package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.UniversalAgentEntity
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

@Composable
fun UniversalAgentRegistryCard(
    agent: UniversalAgentEntity,
    modifier: Modifier = Modifier,
) {
    val brandColors = LocalAnikaBrandColors.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Psychology,
                        contentDescription = null,
                        tint = brandColors.violet,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = agent.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when (agent.status) {
                        "CONNECTED", "AUTHORIZED" -> Color(0xFFE8F5E9)
                        "AUTHENTICATED" -> Color(0xFFE3F2FD)
                        else -> Color(0xFFFFEBEE)
                    },
                ) {
                    Text(
                        text = agent.status,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = when (agent.status) {
                            "CONNECTED", "AUTHORIZED" -> Color(0xFF2E7D32)
                            "AUTHENTICATED" -> Color(0xFF1565C0)
                            else -> Color(0xFFC62828)
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Capabilities: ${agent.capabilities}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Platform: ${agent.platformType} (${agent.protocol})",
                    style = MaterialTheme.typography.bodySmall,
                    color = brandColors.violet,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Budget: $${String.format(Locale.US, "%.2f", agent.spentAmountUsd)} / $${String.format(Locale.US, "%.2f", agent.spendingBudgetUsd)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
