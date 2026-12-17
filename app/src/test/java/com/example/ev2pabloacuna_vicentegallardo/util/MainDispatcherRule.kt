package com.example.ev2pabloacuna_vicentegallardo.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Los ViewModels lanzan corrutinas en Dispatchers.Main, que en una prueba (JVM, sin Android) no existe.
 * Esta regla lo reemplaza por un dispatcher de prueba antes de cada test y lo restaura al final.
 * Con UnconfinedTestDispatcher las corrutinas se ejecutan de inmediato, sin esperas reales.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
