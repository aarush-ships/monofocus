# Notice and attribution

MonoFocus is a derivative of **[Reef](https://github.com/PranavPurwar/Reef)** by **Pranav Purwar**, used under the MIT License.

Most of MonoFocus's code comes from Reef. That includes the app-blocking accessibility service, routines, usage limits, Mindful Launch, usage statistics, most of the settings screens, and the `appintro` onboarding module. Reef's copyright notice is kept in [`LICENSE`](LICENSE), as the MIT License requires.

Reef's README also asks derivative works to:

- show end users a visible link back to the original repository. MonoFocus shows this on **Settings → About**;
- use a different name, package ID and launcher icon. MonoFocus uses the name MonoFocus, the package `com.aarush.monofocus` and its own monochrome icon.

## What MonoFocus changes or adds

New in MonoFocus:

- Focus audio: local MP3 playback that pauses during breaks (`FocusAudioManager.kt`, `FocusAudioCard.kt`)
- Study Vault: pin PDFs and read them during a session (`FocusVaultManager.kt`, `FocusVaultSection.kt`, `InAppPdfViewerDialog.kt`)
- A home-screen countdown widget (`FocusWidgetProvider.kt`, `MonoFocusWorker.kt`)
- A scroll-wheel time picker with haptic ticks (`ScrollWheelPicker.kt`)
- The monochrome visual design, branding, icon and package rename across the app

Everything else started as Reef's code, renamed and restyled. Any bugs in the changes are MonoFocus's own. Please don't report them to Reef.

If you like this app, please consider supporting [Reef](https://github.com/PranavPurwar/Reef) directly.
