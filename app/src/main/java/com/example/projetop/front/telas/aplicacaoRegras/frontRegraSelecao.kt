package com.example.projetop.front.telas.aplicacaoRegras

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun selecaoRegraPopUp(
    conjuntoDeRegras: List<String>,
    opcaoEscolhida: String,
    onDismiss: (String) -> Unit
) {
    var mostrarPopUp by remember {
        mutableStateOf(false)
    }

    Text(
        text = opcaoEscolhida,
        modifier = Modifier
            .clickable { mostrarPopUp = true }
            .padding(8.dp)
    )

    if (mostrarPopUp) {
        AlertDialog(
            onDismissRequest = { mostrarPopUp = false },
            title = { Text(text = "Selecione uma regra") },
            text = {
                Column {
                    conjuntoDeRegras.forEach { regra ->
                        Text(
                            text = regra,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onDismiss(regra)
                                    mostrarPopUp = false
                                }
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarPopUp = false }) {
                    Text(text = "Fechar")
                }
            }
        )
    }
}