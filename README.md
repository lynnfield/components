# Components

[![Maven Central](https://img.shields.io/maven-central/v/com.genovich.components/action?label=Maven%20Central)](https://central.sonatype.com/namespace/com.genovich.components)

Small Kotlin Multiplatform building blocks for composing app logic out of suspend functions.

The logic is the core of the app, and everything else is built around it:

- Every step is an `Action<Input, Output>`: a suspend function with one input and one output. Bigger actions are
  built from smaller ones, passed in through the constructor.
- Every interaction with the outside world is an action too. `Show` publishes its input and a callback, and suspends
  until someone calls the callback with an answer. The logic doesn't know whether that is a screen, a test or a
  console.

## Example

```kotlin
sealed interface Hint {
    data object TooLow : Hint
    data object TooHigh : Hint
    data object Correct : Hint
}

class GuessNumber(
    val askGuess: Action<Hint?, Int>,
    val compare: Action<Int, Hint>,
) : Action<Unit, Int>() {
    override suspend fun invoke(input: Unit): Int =
        updateLoopUntil<Hint?, Int>(null) { hint ->
            val guess = askGuess(hint)
            when (val next = compare(guess)) {
                is Hint.Correct -> OneOf.Second(guess)
                else -> OneOf.First(next)
            }
        }
}
```

Wire it with a `StateFlow` that the UI renders:

```kotlin
val askGuessState = MutableStateFlow<UiState<Hint?, Int>?>(null)

val guessNumber = GuessNumber(
    askGuess = Show(askGuessState),
    compare = Action { guess ->
        when {
            guess < 42 -> Hint.TooLow
            guess > 42 -> Hint.TooHigh
            else -> Hint.Correct
        }
    },
)
```

While `askGuess` waits, `askGuessState` holds a `UiState`: `input` is what to show, and calling `action(50)` answers it.
When there is nothing to ask, the state is `null`.

A test can answer in the same way, with no UI. The `test` module has helpers for it:

```kotlin
@Test
fun findsTheNumber() = runTest {
    val (askGuess, askGuessState) = Show<Hint?, Int>()
    val guessNumber = GuessNumber(askGuess, compare = Action { if (it < 42) Hint.TooLow else Hint.Correct })
    val result = async { guessNumber(Unit) }

    assertEquals(null, askGuessState.answer(10))
    assertEquals(Hint.TooLow, askGuessState.answer(42))
    assertEquals(42, result.await())
}
```

## Modules

Each module is its own artifact, so take only what you need.

| Artifact | What it has |
| --- | --- |
| `action` | `Action`, the suspend function everything else is built from |
| `one-of` | `OneOf`, one of two values: a result or an error, stop or go on |
| `uistate` | `Show` asks the outside world and waits for the answer; `Publish` only tells it something |
| `parallel` | `parallel` runs several functions at once, returns the first result and cancels the rest; `race` does it for functions without an input |
| `while-active` | `whileActive` repeats a block until the coroutine is cancelled |
| `update-loop` | `updateLoop` and `updateLoopUntil`, loops that carry a state from step to step |
| `try` | `Try` turns an error raised inside an action into a `OneOf` result |
| `try-again` | `TryAgain` shows the error and runs the action again |
| `show-progress` | `ShowProgress` shows progress while an action runs |
| `on-demand-feature` | `OnDemandFeature` starts a part of the app when it is opened and stops it when it is closed |
| `combine` | `map`, `combine` and others for `StateFlow`, whose result is still a `StateFlow` |
| `annotations` | `@Node` and `@Diagram`, which [Flowseam](https://github.com/lynnfield/flowseam) reads from the source code |
| `test` | `RecordingAction` and `answer`, for tests that play the outside world |
| `all` | everything above except `test`, in one dependency |

## Install

```kotlin
repositories {
    mavenCentral()
}

dependencies {
    implementation("com.genovich.components:action:0.3.0")
    implementation("com.genovich.components:uistate:0.3.0")
    implementation("com.genovich.components:update-loop:0.3.0")
}
```

Targets: JVM (also for Android), JS and Wasm in the browser, and iOS.

## Good to know

- The block of `whileActive`, `updateLoop` and `updateLoopUntil` should suspend somewhere. A block that never suspends
  keeps its thread busy, which freezes a browser tab.
- One `Show` can show one request at a time. If two coroutines ask through the same one, the later request replaces the
  earlier.
- For three or more functions that take no input, use `race({ … }, { … }, { … })`. The same call to `parallel` can also
  mean an input and two functions.

## Development

```shell
./gradlew jvmTest   # fast
./gradlew allTests  # every target; the browser ones need Chrome, the iOS ones a Mac
./gradlew checkKotlinAbi   # fails if the public API changed
./gradlew updateKotlinAbi  # writes the changed API to the `api` directories, commit them with the change
```

What changed in each version is in [CHANGELOG.md](CHANGELOG.md).

To release, push a tag such as `v0.3.0`. CI tests and uploads that version to Maven Central, and the deployment then
waits in the Central portal until you publish it there.

## License

[Apache License 2.0](LICENSE)
