package com.edvan.falat.ui.wave

import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceWaveDynamicsTest {

    @Test
    fun silenceStaysCalmAndCenterLeadsOuterBarsDuringSpeechAttack() {
        val wave = VoiceWaveDynamics(barCount = 18)
        wave.reset()

        // Silent listening remains calm and low
        repeat(20) {
            wave.step(dtSeconds = 0.016f, targetLevel = 0f, isListening = true, isBusy = false)
        }
        val silentMax = wave.barAmplitudes.maxOrNull() ?: 0f
        assertTrue("Silence waveform should remain calm (<= 0.12), got $silentMax", silentMax <= 0.12f)

        // Sudden syllable spike responds quickly at center while outer edges lag and build smoothly
        repeat(2) {
            wave.step(dtSeconds = 0.024f, targetLevel = 0.92f, isListening = true, isBusy = false)
        }
        val centerAmp = wave.barAmplitudes[8]
        val edgeAmp = wave.barAmplitudes[0]
        assertTrue("Center bar ($centerAmp) should react stronger than edge ($edgeAmp)", centerAmp > edgeAmp)
        assertTrue("Center alpha should reflect intensity", wave.barAlphas[8] > wave.barAlphas[0])
    }

    @Test
    fun fastAttackBeatsSlowDecay() {
        val wave = VoiceWaveDynamics(barCount = 10)
        wave.reset()

        repeat(3) {
            wave.step(dtSeconds = 0.016f, targetLevel = 1.0f, isListening = true, isBusy = false)
        }
        val afterAttack = wave.barAmplitudes[4]

        // Let waveform settle high first
        repeat(15) {
            wave.step(dtSeconds = 0.016f, targetLevel = 1.0f, isListening = true, isBusy = false)
        }
        val peak = wave.barAmplitudes[4]

        // Three frames of silence decay gradually rather than dropping abruptly to zero
        repeat(3) {
            wave.step(dtSeconds = 0.016f, targetLevel = 0f, isListening = true, isBusy = false)
        }
        val afterBriefDecay = wave.barAmplitudes[4]

        assertTrue("Attack should jump noticeably within 3 frames ($afterAttack)", afterAttack > 0.25f)
        assertTrue("Decay should remain fluid rather than collapsing immediately ($afterBriefDecay / $peak)", afterBriefDecay > peak * 0.45f)
    }
}
