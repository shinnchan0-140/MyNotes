# MyNotes

A starter Android handwriting notebook app inspired by the supplied reference screenshots.

## Included in this starter
- Create notebooks and choose a title, cover, paper template, paper color and line color
- Home screen with notebook list
- Rule, plain, grid and dot paper rendering
- Stylus/finger drawing with pen, eraser, undo and clear
- Adjustable line spacing
- Basic dark mode toggle on the home screen
- Notebook names and appearance settings saved locally using SharedPreferences

## Build
1. Open this folder in Android Studio.
2. Let Gradle sync finish.
3. Connect an Android device or start an emulator.
4. Choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

## Important current limitations
This is a starter/MVP, not a complete commercial notes app. Handwriting strokes are currently held in memory and are not yet restored after closing the editor/app. PDF import/annotation, image insertion, audio recording, cloud sync, folders, custom cover upload and handwriting-to-text are not implemented yet. The notebook metadata is saved locally.

Package: `com.example.mynotes`
