package com.example.projetop.front.telas.aplicacaoRegras

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.example.projetop.back.IA.regras.BlocoProduto

class DesenhoBlocos {
    fun desenhar(imagemOriginal: Bitmap, blocos: List<BlocoProduto>): Bitmap {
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

        return imagemSaida
    }

    private fun gerarCorUnica(indice: Int): Int {
        val matiz = (indice * 137.508f) % 360f
        return Color.HSVToColor(floatArrayOf(matiz, 0.9f, 0.95f))
    }

}