package com.grocerypal.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grocerypal.core.engine.calculator.ExpressionEvaluator
import java.math.BigDecimal

@Composable
fun PriceKeypadDialog(
    initialValue: String,
    onDismiss: () -> Unit,
    onApply: (BigDecimal) -> Unit
) {
    var expression by remember { mutableStateOf(if (initialValue.isBlank()) "0" else initialValue) }
    var evalResult by remember(expression) { mutableStateOf(ExpressionEvaluator.evaluate(expression)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Price Calculator",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Expression Display Box
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = expression,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            textAlign = TextAlign.End
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = evalResult.fold(
                                onSuccess = { "= $it" },
                                onFailure = { it.message ?: "Invalid" }
                            ),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = evalResult.fold(
                                onSuccess = { MaterialTheme.colorScheme.primary },
                                onFailure = { MaterialTheme.colorScheme.error }
                            ),
                            maxLines = 1,
                            textAlign = TextAlign.End
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Keypad Grid
                val rows = listOf(
                    listOf("C", "(", ")", "÷"),
                    listOf("7", "8", "9", "×"),
                    listOf("4", "5", "6", "-"),
                    listOf("1", "2", "3", "+"),
                    listOf("0", ".", "⌫", "=")
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (row in rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (btn in row) {
                                KeypadButton(
                                    label = btn,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        when (btn) {
                                            "C" -> expression = "0"
                                            "⌫" -> {
                                                expression = if (expression.length > 1) {
                                                    expression.dropLast(1)
                                                } else {
                                                    "0"
                                                }
                                            }
                                            "=" -> {
                                                evalResult.onSuccess {
                                                    expression = it.stripTrailingZeros().toPlainString()
                                                }
                                            }
                                            else -> {
                                                expression = if (expression == "0" && btn !in listOf("+", "-", "×", "÷", ".")) {
                                                    btn
                                                } else {
                                                    expression + btn
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    evalResult.onSuccess {
                        onApply(it)
                        onDismiss()
                    }
                },
                enabled = evalResult.isSuccess && evalResult.getOrThrow() >= BigDecimal.ZERO
            ) {
                Text("Apply Price")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun KeypadButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isOperator = label in listOf("÷", "×", "-", "+", "=", "C", "(", ")")
    val isAction = label == "="

    val containerColor = when {
        isAction -> MaterialTheme.colorScheme.primary
        isOperator -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surface
    }

    val contentColor = when {
        isAction -> MaterialTheme.colorScheme.onPrimary
        isOperator -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (label == "⌫") {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Backspace,
                contentDescription = "Backspace",
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Text(
                text = label,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
        }
    }
}
