package com.example.androidbasicpostsapiproject.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Reusable JUnit 4 rule that replaces [Dispatchers.Main] with [testDispatcher] before each local
 * JVM unit test and resets it afterwards, following the official Android coroutines testing guide.
 *
 * Local JVM tests run without an Android `Main` Looper, so coroutines launched on `viewModelScope`
 * (which defaults to `Dispatchers.Main.immediate`) would otherwise throw `IllegalStateException`.
 * Installing this rule keeps ViewModel constructors clean instead of injecting a `DispatcherProvider`
 * solely for testing.
 *
 * @param testDispatcher [TestDispatcher] installed as `Main` (defaults to [UnconfinedTestDispatcher]).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val testDispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher = testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
