# Sentosa Android app: architecture (draft for approval)

Matches the approved mockups v2 (`mockups/index.html`). Approved and built: see **section 10, "As built"** for where the code differs from this plan.

---

## 1. Technology choice

| Area | Choice | Why |
|---|---|---|
| Language | **Kotlin** | Google's official Android language, and what Android Studio is built around |
| UI | **Jetpack Compose** (Material 3, restyled) | Modern Android UI. Custom animations such as paint splashes, drips and counters are easy and smooth |
| Min Android version | **Android 8.0 (API 26)** | Covers about 97% of phones in use |
| Target | API 35 | Latest stable |
| Build | Gradle (Kotlin DSL) + version catalog | Android Studio default |
| Navigation | Navigation Compose | Bottom tabs plus inner screens |
| State | ViewModel + Kotlin `StateFlow` | Standard, testable |
| Local data | **Room** (cart, demo orders) and **DataStore** (language, settings) | Everything stays on the phone, so no server or monthly cost |
| Images | Coil | Fast image loading |
| AI wall detection | **Google MediaPipe Interactive Segmenter** (on-device, free) | Built for "tap a point and get the object you touched" |
| Photos | Android Photo Picker + CameraX | Gallery access without permission prompts, plus an in-app camera |
| Video | android-youtube-player (open source) | Plays the company video inside the app |
| Distribution | **GitHub Releases** + GitHub Actions | Free. Your father downloads the APK from a link on his phone |

**Why not a website wrapped as an app, or Flutter?** A wrapped website can't run the on-device AI well and feels less smooth. Flutter would also work, but you chose Android Studio and the app is Android-only, so native Kotlin/Compose fits best and gives the best performance for the room painter.

---

## 2. Big picture

```mermaid
flowchart TB
  subgraph UI["UI layer (Jetpack Compose)"]
    Home[Acasă] --- About[Despre noi] --- Shop[Magazin] --- Contact[Contact] --- Cart[Coș]
    Shop --> Product[Produs] --> Viz[Probează culoarea]
    Home --> Viz
    Cart --> Checkout[Checkout] --> Done[Confirmare]
  end
  subgraph FX["Design system"]
    Theme[SentosaTheme: colours, Playfair + Lato]
    Splash[SplashHost: paint splashes]
    Drip[DripDivider, CountUp, Marble hero]
  end
  subgraph Data["Data layer (all on the phone)"]
    Catalog[(products.json in assets)]
    Room[(Room DB: cart + orders)]
    Prefs[(DataStore: language)]
  end
  subgraph AI["Room painter engine"]
    Seg[MediaPipe segmenter<br/>tap point → wall mask]
    Paint[Recolor engine<br/>keeps shadows and light]
  end
  UI --> FX
  UI --> VM[ViewModels]
  VM --> Repo[Repositories] --> Data
  Viz --> AI
  Contact -.-> Ext[Email app / Google Maps / Facebook / Instagram / B2B portal]
```

**Internet is used only for:** the YouTube video and the external links (Maps, social media, B2B portal). Everything else works offline, including the AI.

---

## 3. Project structure (one module, clear packages)

```
SentosaApp/
├─ app/src/main/
│  ├─ java/ro/sentosa/app/
│  │  ├─ MainActivity.kt            single activity, edge-to-edge
│  │  ├─ SentosaApplication.kt      creates AppContainer (simple manual DI)
│  │  ├─ navigation/                NavHost, bottom bar, routes
│  │  ├─ designsystem/
│  │  │  ├─ theme/                  Color.kt, Type.kt (Playfair/Lato), Theme.kt
│  │  │  ├─ splash/                 SplashHost, Modifier.paintSplash(), BlobGenerator
│  │  │  └─ components/             SentosaButton, Pill, DripDivider, MarbleHero, CountUp, Chips
│  │  ├─ feature/
│  │  │  ├─ home/                   hero, video, promo banner
│  │  │  ├─ about/                  stats, maps, warehouse, awards carousel
│  │  │  ├─ shop/                   grid, search, categories, product detail
│  │  │  ├─ cart/                   cart, checkout, confirmation
│  │  │  ├─ contact/                form, visit us, socials
│  │  │  └─ visualizer/             upload, detection, editor, recolor engine
│  │  └─ data/
│  │     ├─ catalog/                Product model, CatalogRepository (reads JSON)
│  │     ├─ cart/                   Room entities, DAO, CartRepository
│  │     └─ settings/               LanguageRepository (DataStore)
│  ├─ assets/
│  │  ├─ products.json              fictional catalogue (editable without code)
│  │  └─ models/magic_touch.tflite  MediaPipe AI model (~6 MB)
│  └─ res/
│     ├─ values/strings.xml         Romanian (default)
│     ├─ values-en/strings.xml      English
│     ├─ font/                      Playfair Display, Lato (free Google Fonts, bundled)
│     └─ drawable/                  logo, hero marble, maps, warehouse, awards, wallpapers
├─ .github/workflows/release.yml    builds the APK and attaches it to a GitHub Release
└─ ARCHITECTURE.md
```

---

## 4. How the key features work

### 4.1 Paint splashes (`designsystem/splash`)
- **`SplashHost`** is a transparent layer over the whole app. Splashes are drawn above everything, as in the mockup.
- **`Modifier.paintSplash(color, size)`** goes on any button or card. On press it reports the touch position to the host.
- **`BlobGenerator`** makes a random smooth blob plus droplets each time (the same technique as the mockup), so no two splashes look alike.
- Animation: scale 0.1 → 1 with a springy curve, then fade (~0.9 s), drawn on Compose `Canvas` at 60 fps.
- Sizes: small tap = 52 dp, add-to-cart = 95 dp, colour picker = 220 dp, order placed = full screen.
- Also included: drip dividers, splash-behind-counter on scroll, pull-to-refresh drop, and the opening splash on the launch screen (Android SplashScreen API + an animated logo).
- Respects the phone's "Remove animations" accessibility setting.

### 4.2 Shop, cart, checkout (demo)
- The products live in **`products.json`** (name RO/EN, category, price, colours, sizes, image). You can add or change products later without touching code.
- **Cart** is saved in the Room database, so it survives closing the app.
- **Checkout** saves a demo order locally and shows the confirmation. No payment and nothing is sent. A clear "demo" label stays on screen.
- Later upgrade path: swap `CatalogRepository` for one that loads from a real server or shop. The screens don't change.

### 4.3 Contact
- The form has the same fields as the site (First name, Last name, Email, Subject, Message).
- The website's form is protected by Cloudflare anti-bot checks, so the app **cannot send to it**. Instead, **"Trimite" opens the phone's email app with everything filled in**, addressed to the company email. This needs no server and is free.
- "Deschide în Google Maps" opens Google Maps at Str. Fabricii de Zahăr 109. No Maps API key is needed.
- The B2B portal opens in an in-app browser tab (Chrome Custom Tabs).

### 4.4 Languages
- Romanian by default with an RO | EN switch, using Android's per-app language feature (`AppCompatDelegate.setApplicationLocales`). The choice is remembered.

### 4.5 "Probează culoarea" (AI room painter)

```mermaid
flowchart LR
  A[Photo: camera or gallery] --> B[Resize to ~1280 px<br/>keep a copy of the original]
  B --> C[User taps a wall]
  C --> D[MediaPipe Interactive Segmenter<br/>tap point → mask of that wall]
  D --> E[Soften mask edges]
  E --> F[Recolor engine]
  F --> G[New layer: wall i = colour or wallpaper]
  G --> H[Composite all layers → screen]
  H --> I[Before/after · undo · save · share · add paint to cart]
```

- **Detection:** MediaPipe Interactive Segmenter ("magic touch" model, Apache 2.0, free, runs offline in ~100–300 ms). The user's tap tells it *which* wall, so each wall is its own mask and the other walls stay untouched.
- **Recolor so it looks real:** for each pixel in the mask, keep the photo's **brightness** (shadows, light from the window, texture) and replace the **colour** with the paint colour. This is done in the LAB colour space so dark and light paints both look natural. It is a blend, not a flat fill.
- **Wallpaper:** a wallpaper texture is tiled inside the mask and **multiplied by the photo's brightness**, so shadows still fall on it.
- **Layers:** every painted wall is a `WallLayer(mask, fill)`. Undo removes the last change, and before/after shows the original photo.
- **Fixing mistakes:** if a wall isn't fully picked up, tap again on the missing part to **add** to it. An eraser mode **removes** areas that spilled over.
- **Save / share:** to the gallery (MediaStore) or via WhatsApp and other apps (share sheet).
- **Privacy:** the photo never leaves the phone.
- **Honest limits:** it works best on clear photos in daylight. Walls the same colour as the ceiling may merge and need an extra tap. Wallpaper is laid flat and doesn't follow the wall's perspective in this version.
- **Plan B if quality isn't good enough in testing:** add a second free on-device model (DeepLab, ADE20K) that labels "wall" pixels, and combine both masks.

---

## 5. Getting it onto your father's phone (free)

1. The code lives in a **GitHub repository** (free account).
2. When we tag a version (e.g. `v1.0.0`), **GitHub Actions** builds a signed `Sentosa.apk` automatically and attaches it to a **GitHub Release**.
3. On his phone: open the release link, tap the APK, allow "Install unknown apps" for the browser once, then install.
4. Updates: publish a new release and he installs the new APK over the old one. His cart and settings are kept.

The signing key (keystore) is created once on your PC and stored as a GitHub secret. I'll walk you through it. Expected APK size is about **30–40 MB**, mostly the AI model and the fonts.

Optional later: publish on Google Play (one-time $25 fee), which also gives automatic updates.

---

## 6. Quality and testing
- Unit tests: cart totals, recolor maths, blob generator, JSON catalogue parsing.
- Compose UI tests for navigation and add-to-cart.
- Manual testing on the Android Studio emulator, then on a real phone.
- Performance: heavy image work runs off the main thread (coroutines), and the photo is downscaled before AI and recolor.

---

## 7. Build order (once approved)
1. Project setup, theme, fonts, bottom navigation, splash system
2. Acasă, Despre noi, Contact (the website content)
3. Magazin, Produs, Coș, Checkout, Confirmare
4. Probează culoarea (AI room painter)
5. RO/EN translations, polish, launch animation
6. GitHub repo, automatic APK build, first release

---

## 8. Growing into a real shop later (built in from day one)

The app is built so a real backend can be **plugged in later without redesigning the screens**. Each screen talks only to a *repository* interface, never to where the data lives:

```
Screen → ViewModel → CatalogRepository / CartRepository / OrderRepository / AuthRepository
                          ├─ v1: LocalImpl   (JSON + phone database, demo)
                          └─ v2: RemoteImpl  (real online database)
```

Moving to a real shop means writing the `RemoteImpl` classes and changing one line in `AppContainer`.

**Recommended backend: Supabase** (free tier to start: PostgreSQL database, logins, file storage, and an EU data region for GDPR). Firebase is a good alternative.

```mermaid
flowchart LR
  App[Android app] -->|HTTPS| SB[(Supabase<br/>Postgres + Auth + Storage)]
  Admin[Admin web panel<br/>for Sentosa staff] --> SB
  SB --> Pay[Payments<br/>Stripe / Netopia]
  SB --> Mail[Order emails]
  SB -.optional.-> ERP[Sentosa ERP / B2B portal]
  SB --> Push[Push notifications<br/>Firebase Cloud Messaging]
```

| Stage | What gets added | Rough cost |
|---|---|---|
| **v1 (now)** | Demo shop, everything on the phone | Free |
| **v2: real orders** | Online database of products and stock, orders saved on the server, order confirmation emails, customer accounts (email / Google sign-in) | Free tier (Supabase) |
| **v3: running the shop** | Admin web panel for staff (edit products and prices, see and process orders, change status), order status visible in the app, push notifications ("comanda ta a fost expediată") | Free to ~25 $/month |
| **v4: payments** | Card payment via Netopia or Stripe (Romanian-friendly), invoices, delivery cost by courier (Fan Courier / Sameday APIs) | Per-transaction fee |
| **v5: company integration** | Sync products and stock with Sentosa's existing system and B2B portal; B2B customer prices after login | Depends on their system |

Database tables for v2/v3: `products`, `product_variants` (colour, size, price, stock), `categories`, `customers`, `addresses`, `orders`, `order_items`, `order_status_history`. Row-level security means each customer sees only their own orders.

To do in v1 so later is easy: product IDs, prices in bani (integers, no rounding errors) and the order model are already shaped like the future database tables.

## 9. Decisions needed from you
1. **Company email** for the contact form (the website doesn't show one publicly).
2. **GitHub repo: public or private?** Public is simplest: your father just opens a link. With a private repo, the download needs a GitHub login, so I'd share the APK another way (e.g. Google Drive). Note that a public repo makes the Sentosa logo and photos public too. They're already on the website, but check with your father if you want it to stay a surprise.
3. **Images:** I'll copy the logo, maps, warehouse, HQ and award images from sentosaeurope.com into the app. OK?

---

## 10. As built (v1.0): differences from the plan

| Plan | Built | Why |
|---|---|---|
| Room database for cart and orders | SharedPreferences + JSON, behind the same `CartRepository` / `OrderRepository` interfaces | Small data; avoids an annotation processor. Swapping it later doesn't touch the screens |
| DataStore for the language | AppCompat per-app language (`setApplicationLocales`) | Android stores the choice itself, including in the system "App languages" settings |
| MediaPipe Interactive Segmenter | `InteractiveSegmenterLegacy` (MediaPipe 1.2.3) with `magic_touch.tflite`, **plus a colour-aware smart fill** | In MediaPipe 1.2 the new segmenter takes strokes and needs a different model; the legacy one keeps tap-to-select. In testing, the model found plain walls poorly (it is trained on objects), so the "Plan B" from 4.5 is built in: the AI result is used when it is wall-sized, otherwise a smart fill spreads from the tap across similar colour and stops at edges |
| Images loaded with Coil | Website images bundled as resources | No network needed; nothing to load |
| Plan B "DeepLab ADE20K" (only if needed) | **Built in v1.0.1**: DeepLabV3+ MobileNetV2, ADE20K, MLPerf Mobile v0.7 by MediaTek (Apache 2.0, uint8, 2.9 MB, run with TensorFlow Lite 2.17) | Real photos of light rooms (white walls, white ceiling, white bedding) broke both the magic-touch AI and the smart fill. The room model labels every pixel (wall=1, floor=4, ceiling=6, bed=8…). A tap takes the connected area of that class, and the edges are then sharpened from the photo's own colours. Magic touch + smart fill remain the fallback when the room model has no answer. Since v1.0.3 the wall area is also cut at the corners: a corner is a straight, near-vertical line where the brightness jumps (walls facing different ways catch different light), after removing the slow fall-off of light across a wall and ignoring patterns such as a weaving. At most two corners (three walls) are taken. Limits: a corner whose two walls are lit almost exactly the same may be missed (the two walls are then painted together); Erase uses the object AI and then the textured patch under the finger |
| APK ~30–40 MB | ~54 MB (release, ARM phones only) | The MediaPipe native engine for two CPU types is most of it |

Tested on the Android 17 emulator (Pixel, API 37): every screen, the tap / add-to-cart / colour-pick / order splashes, painting and wallpapering in the sample room, AI + smart fill on a gallery photo, saving to the gallery, a demo order, and the RO/EN switch. 12 unit tests cover the cart maths, price formatting, search, the recolour engine and the smart fill.

