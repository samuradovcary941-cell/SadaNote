# Sada Note

Android app for tracking PUBG accounts bought and sold on FunPay. Native port of the original
web app (`index.html`), built on the **Cinema** design from
[Bega2005/template](https://github.com/Bega2005/template/tree/template-cinema): liquid-glass tab
bar, glass back buttons, Lens theme transition, Manrope type.

## Features

Same functions as the web app (`index.html`), field-for-field compatible:

- Accounts through the chain: purchase → waiting for the bindings to settle → listed on FunPay → sold.
  Email/password and phone number with copy buttons, bindings, photo, purchase and sale dates.
- Waiting period (3 / 7 / 14 days or custom): "Ready to list" banner, days left on the card and a
  reminder notification at 10:00 on the due day.
- Quick actions on cards: next status (with Undo), copy short / long description.
- FunPay lot parameters, short and long descriptions (bullet color, bold PUBG MOBILE, 100-char
  counter), translation to English with an editable dictionary, sending the lot JSON plus up to
  10 pictures to the bot.
- Profit after FunPay's withdrawal fee (% + fixed $) and the TMT rate; monthly profit report.
- FunPay (native port of the FunPay module, no WebView): sign in with golden_key (stored with
  EncryptedSharedPreferences), chats with replies, raising lots, a foreground service for
  auto-raise and new-message notifications, forwarding chats to Telegram, and publishing a lot
  straight from an account (descriptions RU/EN, price, lot parameters, pictures, auto delivery).
  The publisher always checks the section form first; fields the form lacks are not sent.
- Password-protected backups (PBKDF2-SHA256 200k + AES-256-GCM), same file format as the web app.
- 4-digit PIN with fingerprint; asked only on a fresh start of the app (not when it just goes to the background).
- Russian, Turkmen, Turkish, English; light/dark theme, accent colors.

## What's new in 1.5.0 / 1.5.1 (1.5.1 also shows the error text if the app crashes)

- Translation to English can be corrected by hand: every phrase has its own editable field (and a redo button); fixes stay in the dictionary.
- Chats show which product the buyer means (lot he is looking at, latest orders), with a one-tap link to your account; the chat list and the notification show it too, and a tap on a notification opens that chat.
- A phone number bound to the in-game account always adds the sentence about rebinding it to the long description (RU and EN).
- "Network error, retry" is gone: only real connection problems say so, everything else shows what FunPay actually answered; chats and raising no longer break each other.
- Several FunPay accounts (one golden_key each): switch in the FunPay and Chats tabs, the background service raises lots and watches chats of all of them.
- "Always online": the background service keeps every added FunPay profile shown as online.
- The PIN / fingerprint is asked only after a fresh start (app swiped away, phone restarted), not when the app goes to the background.

## Copying lots to twinks

- Every FunPay account has a status: **Main** (the one lots are copied from) or **Twink**. Tap the status badge in the FunPay tab to make another account the main one (the first account added is main).
- The "Lots" tab (it replaced the old Report tab): pick the account (the list loads by itself), choose the twinks to copy to, see its lots (they are grouped by game: tick a game to take the whole category, or open it and tick single lots), tick the lots to copy or delete and, for lots with auto delivery, tick the items (one line of the "secrets" field = one item) that go to the twinks.
- Texts, price, lot parameters and pictures are taken from the main lot's edit form and published on each twink through the same checked publisher. A lot the twink already has (same section and title) is skipped; a twink whose currency differs from the main account's is skipped, so a price is never silently converted.
- Not tried on a live FunPay yet: reading your own lots (`/lots/<node>/trade`, `/lots/offerEdit?offer=<id>`) and downloading pictures are written after FunPayCardinal. The result list says what was copied or skipped and why.

## Bonus guides

FunPay tab → "Bonus guides": one lot per guide of the bundled catalog (`assets/bonus_guides.json`, 468 guides with links, taken from the "500 товаров на фанпей" PDF). Pick the account (its sections load by itself); every guide goes to the Tutorial/Guide section of its own game (found by the game named in the title among your sections), the rest to the default section you pick. Tick the guides (search by name or number) and create the lots. Each lot gets the short and detailed description with the "[🎁БОНУС ЗА ОТЗЫВ🎁]" mark and the guide link in the after-payment message; English texts are filled in when the section form has English fields. Required select fields of the section form (e.g. "Тип") are filled in automatically (a "guide"-like option, else the first) and the English title is always set. Lots whose title already exists in the section are skipped. The product link is never put into the public description.

## Build

`./gradlew :app:assembleRelease` → `app/build/outputs/apk/release/`.
GitHub Actions builds every push and publishes a release `v<versionName>` from `main`.

Modules: `core/` (shared engine from the template: settings, languages, transitions) and `app/`.
