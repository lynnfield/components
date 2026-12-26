# Changelog

## 0.3.0

### Breaking

- `Try` has three type parameters instead of four, and its `catch` is a `Catch`. Each `catch(result)` call can now
  return its own type, and `catch.raise(error)` ends the action right away. Change `Try<In, Out, T, Error>` to
  `Try<In, Out, Error>`; the calls to `catch` stay the same.
- `OnDemandFeatureUiState.FeatureAndClose.featureFlow` can be `null`. The projection used to be `null` while the feature
  ran but showed nothing, which hid the close button too. Now it has the `closeFlow` and no `featureFlow`.

### Added

- `annotations`: `@Node` and `@Diagram` for Visual IDE. They exist only in the source code.
- `test`: `RecordingAction`, and `answer`, `answerEach` and `awaitRequest` for playing the UI in tests.
- `all`: one dependency with every module except `test`.
- `race`, which runs any number of functions without an input.
- `combine` for 4, 5, 7, 8 and 9 flows.
- `debounceNull`, which hides the short gap between two requests from the UI.
- `ShowProgress(action)`, which makes its own `StateFlow`.
- API docs in the javadoc jars.

### Changed

- `Show()` without parameters is no longer deprecated. It returns a `Show` and its `StateFlow`.

### Deprecated

- `parallel` with three or more functions and no input. Use `race`: the same call to `parallel` can also mean an input
  and two functions.

## 0.2.1

### Fixed

- A cancelled or late request of a `Show` no longer clears a newer request, which then waited forever.
- `OnDemandFeature` no longer leaves the UI of a closed feature behind.
- `filterNotNull` and `map` of `combine` behave like a `StateFlow` for collectors: no missing first value and no
  repeated values.
