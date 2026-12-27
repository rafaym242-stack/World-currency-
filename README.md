# WorldCurrency

Android currency converter built with Kotlin and Jetpack Compose.

## Starter features
- Choose a base currency and enter an amount.
- Fetch the latest available reference exchange rates from the Frankfurter API.
- Display conversions for the currencies returned by the API.
- Search the converted-currency list.
- Manually refresh rates and view the rate date.
- Material 3 dark interface.

## Important about rates
Rates are the latest reference rates published by the data provider. They are not tick-by-tick forex trading prices and may not update continuously during the day.

## Build
Open this repository in Android Studio and allow Gradle sync, then run the app on an Android device or emulator.

The app can convert only currencies supported by the selected rate provider; it does not claim to cover every currency in existence.
