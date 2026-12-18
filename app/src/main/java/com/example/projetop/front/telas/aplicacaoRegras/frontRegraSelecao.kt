package com.example.projetop.front.telas.aplicacaoRegras

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun selecaoRegraPopUp(
    conjuntoDeRegras: List<String>,
    onSelecionar: (String) -> Unit,
    onFechar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text(text = "Selecione uma regra") },
        text = {
            Column {
                conjuntoDeRegras.forEach { regra ->
                    Text(
                        text = regra,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelecionar(regra)
                                onFechar()
                            }
                            .padding(vertical = 12.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onFechar) {
                Text(text = "Fechar")
            }
        }
    )
}