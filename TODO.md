# sola-game-engine TODO list

## Known Bugs List

* Gui: `StyleContainer` computed style cache leaks on browser platform
    * cache is keyed by method reference (ex. `BaseStyles::visibility`), but TeaVM creates a new instance per evaluation
        * cache never hits and grows until a style change clears it (1000 `isVisible()` calls -> 1000 entries, JVM has 1)
    * fix: use `static final` property keys (like the conditions in `ConditionalStyle`)
        * `getPropertyValue` needs to accept `Function<? super Style, ...>`
        * public API impact: external callers passing method references would still leak
* Gui: `ConcurrentModificationException` when children are changed inside a mouse or touch event listener
    * ex. button `onAction` that removes itself or calls `clearChildren()` on its parent
    * fix: iterate a snapshot in `GuiElement` `onMousePressed`, `onMouseReleased`, `onMouseMoved` and `onTouch` (or use `CopyOnWriteArrayList`)
* Gui: `Visibility.NONE` element with nested children causes a full layout every frame
    * `LayoutUtil#rebuildLayout` only clears `isLayoutChanged` for the hidden element and not its descendants
    * fix: call `clearChildLayoutChanged(child)` instead
* Gui: `GuiEventListenerList#once` never registers the listener so it never fires
    * after fixing, removing itself during `emit` will also cause a `ConcurrentModificationException`
* Gui: `BaseStyles.Builder#setPaddingVertical` swaps left and right padding
* Gui: `isFocussed`, `isActive` and `requestFocus` throw `IllegalStateException` for detached elements
    * `isVisible` does as well if the element has a focus style
    * fix: `isFocussed` should check `isAttached()` first, `requestFocus` needs its own guard
* Gui: `Visibility.NONE` children still count towards `gap` in `LayoutUtil#updateAlignment`

### Low-priority bugs

* Gui: `StyleContainer` `hasHoverCondition` and `hasActiveCondition` never reset to false after styles are removed
* Gui: `childrenIterator().remove()` skips layout invalidation and leaves the removed child's parent set
    * fix: return a read-only iterator
* Gui: `findElementById` throws `ClassCastException` if the id matches an element of a different type (docs only mention null)
* Gui: (needs reproduced) `TextGuiElement` and `TextInputGuiElement` do not update `currentFontId` when the font is already loaded
    * changing back to the default font may keep the previous font
* JavaDocs and Sources no longer appear to be available in template project, perhaps issue with jitpack.io?
    * possibly related to: https://github.com/jitpack/jitpack.io/issues/8010

-----------------------------------------------------------------------------------------------------------------------

## Planned Cleanup List

* `GuiElement` performance
    * `isLayoutChanged` walks to the root and creates a stream for every element every frame
        * check attachment once and then recurse over the flags (1000 elements: ~24-46us -> ~3us)
    * mouse and touch events call `isVisible()` per element which re-walks all ancestors, only own visibility is needed
    * lazily create the listener lists in `GuiEventListenerList` (11 `ArrayList`s per element currently)
* `GuiElement` public API
    * document that `findElementsByType` ignores subclasses (`GuiTheme` uses it)
    * `isActive()` is a getter that can change state and trigger a new layout

-----------------------------------------------------------------------------------------------------------------------

## TODO List

### Low priority (not ordered)

* Gui animation system
    * might need a new "AnimatedProperty" concept perhaps?
* Particle System
    * appearance
        * modify size over lifetime option
        * modify size by velocity
        * modify color over the lifetime option (kind of like how opacity currently is handled)
    * movement
        * modify velocity over the lifetime
    * consider adding support for "pooling" for potential performance improvement
    * consider adding a "max particles" option if performance is a concern
* support mp3 on `SwingSolaPlatform`
* research possible benefits of updating to Java 21
    * teavm 0.9.0 has support now
    * Android does not have support yet (https://developer.android.com/build/jdks)
* research possible benefits of updating to Java 25
    * teavm 0.13 has support now
    * Android does not have support yet (https://developer.android.com/build/jdks)
* Consider adding rotation to TransformComponent
    * Would need to update rendering stuff
    * Would need to update physics stuff
        * Not just colliders, but also impulse collision resolution potentially
* Gui performance improvements
    * consider splitting layout and paint styles to prevent extra calculations
        * changing background color doesn't affect layout
        * changing border color doesn't affect layout `if a border is already set`
* Research Virtual File System
    * ability to mount archives of some sort
        * possible example, instead of png use different file format that many can be compressed into one larger file
            * path /test
            * contents 100 100 ffffffff 00ff00ff
* Investigate possible Steam integrations
    * CloudSave integration
    * Controls integration
* Gui json features
    * consider an event map of some sort for when loading gui documents
        * could also have an "event id -> event function" map that can be used as part of gui doc loading
        * elements could then add event listeners from this map
        * ie. (`mousePress` -> `doSomething`)
    * implement "Style sheet" JSON concept
        * gui json documents can reference these for use
* Rendering
    * Ability to change line width when drawing
    * Add a way to do gradients?
        * maybe just linear at first?
        * maybe just a convenience method for generating gradient SolaImages?
* Implement "grow" concept for GuiElement children
    * grow and shrink
* REST client + server
    * ability to send and process Authorization header
* Lighting
    * implement more light types other than just point lights
    * https://www.redblobgames.com/articles/visibility/
    * https://www.roguebasin.com/index.php?title=Field_of_Vision
* Consider adding a "debug console" option
    * While open can toggle things like render debug outlines and debug spatial hashmap stuff
    * Could also maybe allow adding custom commands
    * Should probably always use a "default font" if it is implemented
    * Possibly also have ability to show light maps if lighting is enabled
* Browser Platform
    * Keep an eye on Cheerpj for the future of browser stuff (it doesn't support Java 17+ yet)
        * https://labs.leaningtech.com/cheerpj3/getting-started/Java-app
    * modularize (requires figuring out how to modularize parts of teavm needed)
        * ensure `SimpleSolaBrowserFileServer` and `SolaBrowserFileBuilder` in `tools` is exposed as well
    * Possibly finish implementing BrowserCanvasRenderer?
    * Consider web worker for game loop
        * main thread creates needed dom events
        * mouse and key events sent to worker
        * worker sends ImageData to main thread to render
        * (this approach may improve performance for StressTestExample to work better)
* Scripting language
    * How will that work with browser implementation?
    * Maybe a custom Domain Specific Language?
        * Perhaps JSON that describes what Systems to load with what settings
        * Describe Scenes and Entities / components
    * Needs to be able to update ECS things
    * Needs to be able to assign mouse hover and click callbacks
    * Needs to be able to assign keyboard press callbacks
* Camera
    * Possibly allow multiple cameras (think split screen games)
* Android keyboard input is not fully implemented
    * AndroidSolaPlatform#mapKeyCode does not support all key codes!
* Browser platform `setVirtualKeyboardVisible` support would be nice to have

-----------------------------------------------------------------------------------------------------------------------
