package com.example.projetop.front.telas.aplicacaoRegras

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.example.projetop.back.IA.regras.BlocoNivel
import com.example.projetop.back.IA.regras.BlocoProduto
import com.example.projetop.back.IA.regras.NivelRegra

class DesenhoBlocos {
    fun desenhar(
        imagemOriginal: Bitmap,
        blocos: List<BlocoProduto>,
        blocosNiveis: List<BlocoNivel> = emptyList()
    ): Bitmap {
        val imagemSaida = imagemOriginal.copy(Bitmap.Config.ARGB_8888, true)
        val tela = Canvas(imagemSaida)

        val pincelBorda = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = (imagemSaida.width * 0.006f).coerceAtLeast(6f)
            isAntiAlias = true
        }

        val pincelPelicula = Paint().apply {
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        blocos.forEachIndexed { indice, bloco ->
            val corBase = gerarCorUnica(indice)
            val retangulo = RectF(bloco.x1, bloco.y1, bloco.x2, bloco.y2)

            pincelPelicula.color = corBase
            pincelPelicula.alpha = 75
            tela.drawRect(retangulo, pincelPelicula)

            pincelBorda.color = corBase
            pincelBorda.alpha = 255
            tela.drawRect(retangulo, pincelBorda)
        }

        val pincelNivel = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = (imagemSaida.width * 0.009f).coerceAtLeast(9f)
            isAntiAlias = true
        }

        val pincelFundoTexto = Paint().apply {
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val tamanhoTexto = (imagemSaida.width * 0.032f).coerceAtLeast(32f)
        val pincelTexto = Paint().apply {
            color = Color.WHITE
            textSize = tamanhoTexto
            isFakeBoldText = true
            isAntiAlias = true
        }

        for (blocoNivel in blocosNiveis) {
            val corNivel = obterCorNivel(blocoNivel.nivel)
            val retangulo = RectF(blocoNivel.x1, blocoNivel.y1, blocoNivel.x2, blocoNivel.y2)

            pincelNivel.color = corNivel
            tela.drawRect(retangulo, pincelNivel)

            val larguraTexto = pincelTexto.measureText(blocoNivel.nomeNivel)
            val espaco = 12f
            val fundoTexto = RectF(
                retangulo.left,
                retangulo.top,
                retangulo.left + larguraTexto + espaco * 2,
                retangulo.top + tamanhoTexto + espaco * 1.5f
            )

            pincelFundoTexto.color = corNivel
            tela.drawRect(fundoTexto, pincelFundoTexto)
            tela.drawText(
                blocoNivel.nomeNivel,
                retangulo.left + espaco,
                retangulo.top + tamanhoTexto + espaco * 0.3f,
                pincelTexto
            )
        }

        return imagemSaida
    }

    private fun gerarCorUnica(indice: Int): Int {
        val matiz = (indice * 137.508f) % 360f
        return Color.HSVToColor(floatArrayOf(matiz, 0.9f, 0.95f))
    }

    private fun obterCorNivel(nivel: NivelRegra): Int = when (nivel) {
        NivelRegra.N1GO -> Color.rgb(0, 200, 255)
        NivelRegra.N2GO -> Color.rgb(255, 193, 7)
        NivelRegra.N3GO -> Color.rgb(156, 39, 176)
        NivelRegra.N4GO -> Color.rgb(255, 87, 34)
        NivelRegra.N5GO -> Color.rgb(34, 139, 34)
        NivelRegra.N1GE -> Color.rgb(159, 139, 34)
        NivelRegra.N2GE -> Color.rgb(34, 139, 169)
        NivelRegra.N3GE -> Color.rgb(147, 139, 34)
        NivelRegra.N4GE -> Color.rgb(34, 147, 34)
        NivelRegra.N5GE -> Color.rgb(54, 36, 95)
        NivelRegra.N1PGO -> Color.rgb(233, 30, 99)
        NivelRegra.N2PG0 -> Color.rgb(200, 0, 0)
        NivelRegra.N3PGO -> Color.rgb(21, 70, 200)
        NivelRegra.N4PGO -> Color.rgb(121, 85, 72)
        NivelRegra.N1I -> Color.rgb(0, 200, 83)
        NivelRegra.N2I -> Color.rgb(255, 105, 180)
        NivelRegra.N3I -> Color.rgb(128, 0, 32)
    }
}