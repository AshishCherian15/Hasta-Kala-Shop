# Hasta Kala Shop

Hasta Kala Shop is an Android app for artisan inventory, quick billing, profile management, and sales analytics. It is built with Kotlin, Jetpack Compose, Room, Coil, and Material 3.

## What it includes

- Quick sale flow with multi-product carting and per-variant pricing
- Inventory control with add, view, edit, delete, and stock adjustments
- Product and profile images bundled into the app for offline use
- Built-in artisan profile, shop logo, and shop photo defaults
- Sales history, alerts, and analytics screens
- AI-assisted features for descriptions and pricing suggestions

## Embedded images

The current project ships the catalog and profile assets inside the APK through `app/src/main/res/drawable/`.

Included image resources:

- `handmade_bag`
- `terracotta_vase`
- `woven_sling_bag`
- `silk_scarf`
- `ceramic_mug`
- `sage_keychain`
- `ikat_runner`
- `terracotta_pot`
- `brass_temple_bell`
- `block_print_table_runner`
- `macrame_wall_hanging`
- `beaded_earrings`
- `lac_bangles_set`
- `copper_bottle`
- `handpainted_coasters`
- `ceramic_bag`
- `artisan_profile_photo`
- `shop_logo`
- `shop_photo`
- `app_icon`

## Requirements

- Android Studio Hedgehog or newer
- JDK 17
- Android SDK 34

## Build

```bash
./gradlew clean :app:assembleDebug
```

On Windows PowerShell:

```powershell
./gradlew.bat clean :app:assembleDebug --no-daemon --console=plain
```

## Install on device

1. Connect the phone by USB.
2. Enable USB debugging.
3. Run the debug build from Android Studio or install the APK from `app/build/outputs/apk/debug/`.

## Project notes

- Existing runtime-uploaded images are stored in the app's internal files directory.
- The seeded catalog now prefers bundled drawable images so fresh installs show product and profile photos immediately.
- A remote fallback is still used only for any missing catalog image that is not yet bundled.

## Repository layout

- `app/src/main/java/com/hastakala/shop/` - app source code
- `app/src/main/res/` - drawables, launcher icon, and other resources
- `app/src/main/AndroidManifest.xml` - app manifest and launcher icon wiring

## License

Add a license file before publishing publicly.