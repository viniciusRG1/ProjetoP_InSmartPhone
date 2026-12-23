package com.example.projetop.back.IA.regras

import android.util.Log
import com.example.projetop.back.IA.tagsFamiliaZap


fun proporcaoMineiro(nrGeral: Float, nrAlvo: Float): Float {
    return (nrAlvo / nrGeral)
}

fun somaMais1Zap(nrAlvo: Float, caixaDetectada: CaixaDetectada): Float {
    Log.d("teste ta entrando na familia zap", tagsFamiliaZap.toString())
    for(item in tagsFamiliaZap){
        if(caixaDetectada.tag == item){
            return nrAlvo + 1f
        }
    }
    Log.d("teste ta saindo na familia zap", "0")
    return nrAlvo
}