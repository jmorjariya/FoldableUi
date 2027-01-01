# Orime

*Orime* is Japanese for a crease. This is a Jetpack Compose UI showcase in which every screen is a sheet of
origami paper: one day in Kyoto, on fourteen screens, designed for foldables first and just as complete on a
tall phone such as the Galaxy S26 Ultra or the Pixel 10 Pro.

All data is static. The app has no network access and asks for no permissions.

![Today on a phone, unfolded, and half open on a table](docs/gallery/hero.webp)

## Screens

| Screen | What you can do |
| --- | --- |
| **Welcome** | Fold a flat sheet into a crane: drag it, press the button, or bend the device |
| **Pack** | Deal out the twelve sheets and pick one |
| **Today** | See where to be next, with a glance at all the other screens |
| **Calendar** | Leaf through months, open a day, add an event and take it back |
| **Rooms** | Light the rooms of a paper house, dim the lamps, set the heating |
| **Kitchen** | Cook step by step, with a fan that folds up as the timer runs, and servings that recalculate |
| **Wallet** | Shuffle three cards, follow the week's spending, top up the transit card |
| **Atlas** | Drag and zoom a folded map, and follow the route through the day |
| **Weather** | Drag through the hours and watch the sky over Kyoto change from morning to night |
| **Mail** | Read, star, archive and answer letters. The reply leaves as a paper plane |
| **Reader** | Turn the pages of *The Book of Tea*, change the letter size, mark a page |
| **Kirigami** | Cut a folded sheet and open it to see the pattern |
| **Music** | Turn a pleated record, scrub, shuffle and repeat. It makes no sound |
| **Move** | Compare the day with your goals, retrace a climb, start a simulated walk |

![The screens on an unfolded device](docs/gallery/unfolded.webp)

![The screens on a tall phone](docs/gallery/phone.webp)

## How it adapts

A screen never asks which device it is on. The window size and the hinge are turned into a `Spread`, and each
screen is written against that:

| Spread | When | What happens |
| --- | --- | --- |
| `Single` | Phones, and the cover of a closed foldable | One page, with the dock along the bottom |
| `Facing` | Windows at least 600 dp wide | Two pages that meet at the crease, with the dock at the side |
| `Stacked` | Half open on a table, or a flip phone bent at a right angle | The picture stands up, the controls lie below the crease |

Text and controls keep off the crease. Drafts, timers, cuts and whatever else you have started survive folding and
unfolding.

Drafts, added events, letters, bookmarks, cuts and the kitchen timer also come back when Android closes the app in the
background. Swipe the app away and the day starts afresh.

![Half open on a table](docs/gallery/tabletop.webp)

## Motion that never moves the layout

- Everything moves with one gesture: it folds.
- Controls keep their exact size and place while they work, when they are done, and when their text changes. Motion
  happens while drawing, not while measuring.
- Text that can change reserves room for the longest thing it may say.
- Screens draw no frames while nothing on them is moving.

The tests check this: they compare the position of controls before, during and after an action, and lay out every
screen in all reference windows, also with large letters.

There is a dark theme with its own colours. Text has a contrast of at least 4.5:1 on every sheet in both themes.

![Dark theme](docs/gallery/dark.webp)

## Run it

You need a version of Android Studio that supports Android Gradle Plugin 9.5, and the Android SDK platform 37.2. The app
runs on Android 8.0 (API 26) and later.

Open the folder in Android Studio and run `app`, or install it on a connected device:

```
./gradlew :app:installDebug
```

To see the fold without a foldable, create a *Pixel Fold* type emulator and move its hinge under
*Extended controls → Virtual sensors*.

## Test it

```
./gradlew :app:testDebugUnitTest
./gradlew :app:createDebugUnitTestCoverageReport -Pcoverage
```

The tests run on the computer with Robolectric, no device needed. The coverage report is written to
`app/build/reports/coverage`.

GitHub runs the tests, lint and a release build for every pull request and every push to `main`.

## Where things are

```
app/src/main/java/com/example/foldableui
├── app          destinations, navigation, dock, pack
├── day          the static day: people, events, trip
├── feature      one package for each screen: its state, its layout, its drawing
└── ui
    ├── fold        hinge and window → Spread, pages, insets
    ├── motion      entrances, folding, page turns
    ├── paper       origami figures and how they fold
    ├── components  buttons, sliders, switches, cards, fields
    └── theme       the twelve sheets, type, shapes
```

State lives in plain classes owned by `OrimeViewModel`, and can be tested without any UI. The plans the app was
built from are in [docs/superpowers/plans](docs/superpowers/plans).

## Credits

- Typefaces: [Mona Sans](https://github.com/github/mona-sans) and
  [Literata](https://github.com/googlefonts/literata), SIL Open Font License 1.1
- Icons: [Material Symbols](https://github.com/google/material-design-icons) by Google, Apache License 2.0
- Text in Reader: *The Book of Tea* by Kakuzo Okakura, 1906, in the public domain

The licences are in [licenses](licenses). The places in Atlas and Move are real, but their positions, heights and
times are approximate or made up, so please don't navigate by them. All people and businesses are fictional.
