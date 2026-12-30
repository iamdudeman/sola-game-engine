# sola-game-engine TODO list

## Known Bugs List

* Gui: `StyleContainer` computed style cache leaks on browser platform
    * cache is keyed by method reference (ex. `BaseStyles::visibility`), but TeaVM creates a new instance per evaluation
        * cache never hits and grows until a style change clears it (1000 `isVisible()` calls -> 1000 entries, JVM has 1)
        * still happens after updating to teavm 0.17.1, so it needs to be fixed in the engine (or contributed to teavm)
    * fix: use `static final` property keys (like the conditions in `ConditionalStyle`)
        * `getPropertyValue` needs to accept `Function<? super Style, ...>`
        * public API impact: external callers passing method references would still leak
* Assets: (needs reproduced) `AssetHandle` is not thread safe so `executeWhenLoaded` callbacks could be lost
    * assets load on separate threads and `setAsset` is `synchronized`, but `executeWhenLoaded` is not
        * callback added while `setAsset` is notifying subscribers might never run (ex. image or gui document never appears)
        * could also cause a `ConcurrentModificationException` in `setAsset`
    * fix: guard `asset` and `onLoadSubscribers` with the same lock, but run callbacks outside of it
* Entity parenting: `TransformComponent`
    * physics moves parented entities every update even with zero velocity
        * `PhysicsSystem` reads world position (`getTranslate`) but writes it back as local position
        * child at x=11 with parent at x=10 went to 21, 31, 41 over 3 updates
        * (needs reproduced) same pattern in `ImpulseCollisionResolutionSystem#adjustForSinking` and `TransformAnimatorComponent`
    * `NullPointerException` from `getX`, `getY` and scale getters after the parent is destroyed
    * scale of grandparents is ignored since `getScaleX` and `getScaleY` use the parent's own scale only
    * `TransformComponent.Mapper` loses parenting on save/load
        * parent id is not written and world values are saved as local ones
* Physics: negative scale (flipped sprite) with a collider throws `IllegalArgumentException` from `Rectangle`
    * reproduced with `ColliderShapeAABB`, the circle and sprite shapes also need checked
* Physics: circles with the same center never separate because the collision normal is zero
* Lighting: `ScreenSpaceLightMapGraphicsModule` ignores the camera, but lights should follow their entities
    * camera moved by 100 left the light drawn at x=150 instead of x=50
    * camera scale likely needs applied to radius and offset as well
* Input: `TouchInput`
    * finger held still is no longer an active touch after one frame
    * touch id of 10 or more throws `ArrayIndexOutOfBoundsException` (browser passes the raw touch identifier)
    * touch that begins and ends between two updates never reports `ENDED`
* Input: (needs reproduced) Android second finger press and release use the position of the first finger
    * `AndroidSolaPlatform#emitTouchEvent` calls `event.getX()` and `event.getY()` without the pointer index
* Input: key press and release between two updates is lost (likely the same for mouse buttons)
* Assets: (needs reproduced) `AssetLoaderProvider#loadAssetsFromAssetList` never registers `imageAssets`
* Assets: (needs reproduced) `BulkAssetLoader` is not thread safe
    * completion could run twice since the count is read outside of the synchronized increment
    * `BulkAssetHandle#onComplete` could lose callbacks (similar to `AssetHandle`)
* Assets: `SpriteSheet#getSprite` returns `null` for an unknown id (not marked `@Nullable`) and the sprite then looks like it is still loading
* Rendering: `Renderer#drawString` with an `AffineTransform`
    * gaps between letters grow (0, 10, 30, 60, 100) and the caller's transform is modified
* Rendering: `SolaMath#fastRound` is wrong for negative numbers (-1.6 -> -1), so drawing can be a pixel off at left and top edges
* Rendering: `Color#shade` resets alpha to 255 (likely the same for `Color#tint`)
* Animation: `SpriteAnimatorComponent`
    * `playAnimation` with an unknown id throws an unhelpful `NullPointerException`
    * leftover frame time is dropped so animations can run slow (90ms frames at 60 updates per second are 10% slow)
* Animation: `TransformAnimatorComponent` with a duration of 0 never applies the end values
* Game loop: (needs reproduced) `isRunning` and `isPaused` are not `volatile` but are used from multiple threads
* Input: (needs reproduced) state is written on the UI thread and read on the game thread without synchronization

### Low-priority bugs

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
* Rendering performance
    * `ScreenSpaceLightMapGraphicsModule` allocates ~7.5 MB per frame at 800x600 (~5ms with one light), reuse the buffers
    * `Layer#add` walks the list for every item (5,000 items: ~10ms, 20,000 items: ~154ms)
        * append and then sort once when drawing (needs to be a stable sort)
    * `fillRect` draws one pixel at a time by column (800x600: ~0.23ms vs ~0.014ms for `clear`), fill opaque rectangles by row
    * `SolaImage#resize` builds a `String` cache key on every call
    * `Color#of` cache has no size limit
* Game loop has no limit on catch-up updates (3 second stall -> 180 updates before the next render)
* Remove `QuadTreeNode#remove` since the engine never uses it
    * it can miss entities and after a split it can loop until out of memory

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
    * Android does not have support yet (https://developer.android.com/build/jdks)
* research possible benefits of updating to Java 25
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
