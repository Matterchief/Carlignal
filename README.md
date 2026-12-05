# Carlignal

It is a well-documented fact of human civilization—though seldom documented in the sort of leather-bound volumes historians prefer—that if you put more than four people in the same room, three of them will begin talking at once, one will ask a sensible question that nobody notices until Tuesday, and someone else will post forty-seven pictures of a dog.

Signal is a remarkably fine piece of cryptographic engineering. It guards your secrets with the quiet, unblinking professionalism of a vault built by paranoid Swiss clockmakers. Unfortunately, when it comes to **group chats**, the experience has historically resembled trying to hold a town hall meeting inside a broom cupboard while everyone shouts through a single brass letterbox.*

**Carlignal** exists to solve that one, singular, nagging complaint: that Signal's group chats ought not to be quite so awful.

It is an Android fork of [Signal-Android](https://github.com/signalapp/Signal-Android) that remains **100% compatible with regular Signal users and Signal's servers**, because persuading seventeen friends to migrate to a brand-new messaging app is a feat roughly equivalent to herding cats across a busy harbour in a fog.

*\*And occasionally someone shoves a poll through the letterbox, which is helpful, provided you can still find it six hours later under a drift of memes.*

---

## What Carlignal Fixes (Without Breaking Everyone Else)

### 1. Actual Threading, Rather Than Archaeological Excavation
In standard group chats, replying to a message from twenty minutes ago is a bit like tossing a note into a river and hoping the recipient is standing downstream with a net.
- **Inline Thread Reply Composer:** Tap any quoted or replied-to message and the thread sheet now includes a live reply counter and a proper reply box right at the bottom. You can hold an entire side conversation without dragging the rest of the group along by the ankles, and stock Signal users still receive standard quoted replies.
- **Active Threads Browser:** Open **Threads** from the group menu to view every active reply chain in the chat, sorted by most recent activity, with reply counts and a one-tap jump back into the conversation.

### 2. Notifications With a Modicum of Common Sense
A phone buzzing thirty-four times in ninety seconds because two people are debating pizza toppings is not a notification; it is a small, pocket-sized siege. Open **Sounds & Notifications → Carlignal smart rules** in any group to restore peace:
- **Keyword Alerts:** Supply a list of watchwords (comma-separated, case-insensitive) that will politely cut through mute and quiet hours when someone finally says something relevant—like `urgent`, `dinner`, or your own name.
- **Per-Group Quiet Hours:** Put a specific chat to bed on its own schedule (overnight ranges like `22:00 – 08:00` work properly, because midnight is not actually a mysterious barrier to arithmetic), while still letting VIPs and keywords through.
- **Burst Cooldown:** Cap a lively group to buzz at most once every 1, 5, 15, or 30 minutes. The messages still arrive; your sanity merely stays attached.
- **VIP & Muted Members:** Always hear from the people whose messages actually matter, or quietly silence the notifications of the member who types one word per message and hits send after each one—without the diplomatic incident of blocking them.

### 3. Group Catch-Up & Organization
Returning to a group chat after three hours away should not require a packed lunch and a team of Sherpas.
- **Group Catch-Up Digest:** Open **Group catch-up** from the group toolbar menu for a single, scannable briefing of recent **mentions & replies to you**, **active polls**, **pinned messages**, and **shared links**. Tap any entry to jump straight to it.
- **Starred Messages & Better Search Unlocked by Default:** Bookmarks (Starred Messages) and enhanced search are switched on out of the box—no hunting through hidden menus required.**

### 4. Group Events That Regular Signal Users Can Actually Read
Planning a get-together in a group chat usually ends with someone asking *"Wait, what time was that again?"* roughly eleven minutes after the event began.
- **Create Event Composer:** Open **Create event** from the group menu to fill in a title, date/time, optional location, and notes. Carlignal posts it as a crisp, structured announcement with emoji RSVP cues (`👍 Going · 🤔 Maybe · ❌ Can't make it`), so people on stock Signal can read it and RSVP without needing a single line of new protocol.

### 5. Side-by-Side Installation
Carlignal uses its own application ID (`com.carlignal.app`), meaning it installs politely alongside stock Signal rather than staging a coup over your existing installation.

*\*\*There is a peculiar law of software development stating that the most useful features are always kept behind a toggle labelled "Experimental" for approximately four years.*

---

## "Wait—Was This Vibe-Coded? Did You Compromise Signal?"

A fair question, and frankly the *correct* question to ask whenever someone hands you a modified cryptography app and says *"trust me, I fixed the group chats."*

Let us be entirely upfront: **yes, Carlignal was built with AI assistance**, and **no, you should never blindly trust an AI—or a human, for that matter—with your encrypted messages.** Trust in security software is not a feeling; it is a `git diff`.

Here is what Carlignal actually touches, and—more importantly—what it leaves strictly alone:

- **What was NOT touched:** Zero lines were changed in `libsignal`, encryption, key exchange, identity verification, safety numbers, SQLCipher database encryption, Signal server URLs, certificates, or network transport. No new third-party libraries, trackers, or network calls were added.
- **What WAS touched:** Purely client-side UI screens, local-only notification filtering rules (stored in local Android `SharedPreferences`), read-only queries against your existing local message database, and standard `MessageSender.send()` calls using Signal's own unmodified sending pipeline.
- **Why it's easy to verify:** The entire Carlignal patchset over upstream Signal-Android `8.38.2` (`a9e65a59fb`) is **22 files**—most of them self-contained new Kotlin files under `org.thoughtcrime.securesms.carlignal`. You can audit every single changed line yourself in five minutes:

```bash
# Inspect every changed file against upstream Signal 8.38.2
git diff a9e65a59fb..HEAD --stat

# Read the entire patch line by line
git diff a9e65a59fb..HEAD
```

### Exact Map of All Changes

**New Carlignal files (client-side UI, local rules & tests):**
- [`app/src/main/java/org/thoughtcrime/securesms/carlignal/notifications/CarlignalGroupNotificationRules.kt`](app/src/main/java/org/thoughtcrime/securesms/carlignal/notifications/CarlignalGroupNotificationRules.kt) — Local JSON rules store & pure logic for keywords, quiet hours, burst cooldown, and VIP/muted members.
- [`app/src/main/java/org/thoughtcrime/securesms/carlignal/groups/CarlignalThreadsBottomSheet.kt`](app/src/main/java/org/thoughtcrime/securesms/carlignal/groups/CarlignalThreadsBottomSheet.kt) — Active Threads browser (read-only local query over existing quotes).
- [`app/src/main/java/org/thoughtcrime/securesms/carlignal/groups/CarlignalCatchUpBottomSheet.kt`](app/src/main/java/org/thoughtcrime/securesms/carlignal/groups/CarlignalCatchUpBottomSheet.kt) — Group Catch-Up digest (read-only local query for mentions, replies, open polls, pins, links).
- [`app/src/main/java/org/thoughtcrime/securesms/carlignal/groups/CarlignalCreateEventBottomSheet.kt`](app/src/main/java/org/thoughtcrime/securesms/carlignal/groups/CarlignalCreateEventBottomSheet.kt) & [`CarlignalEventFormatter.kt`](app/src/main/java/org/thoughtcrime/securesms/carlignal/groups/CarlignalEventFormatter.kt) — Formats plain-text event announcements and sends via standard `MessageSender.send()`.
- [`app/src/main/res/values/carlignal_strings.xml`](app/src/main/res/values/carlignal_strings.xml) — UI strings for Carlignal features.
- [`app/src/test/java/org/thoughtcrime/securesms/carlignal/CarlignalFeaturesTest.kt`](app/src/test/java/org/thoughtcrime/securesms/carlignal/CarlignalFeaturesTest.kt) — Unit tests covering keyword matching, quiet hours, cooldowns, VIP/muted senders, and event formatting.

**Modified upstream Signal files (wiring & rebranding only):**
- **Inline thread replies:** [`MessageQuotesBottomSheet.kt`](app/src/main/java/org/thoughtcrime/securesms/conversation/quotes/MessageQuotesBottomSheet.kt), [`MessageQuotesViewModel.kt`](app/src/main/java/org/thoughtcrime/securesms/conversation/quotes/MessageQuotesViewModel.kt), [`message_quotes_bottom_sheet.xml`](app/src/main/res/layout/message_quotes_bottom_sheet.xml)
- **Group toolbar menu hooks:** [`conversation_active_group_options.xml`](app/src/main/res/menu/conversation_active_group_options.xml), [`ConversationOptionsMenu.kt`](app/src/main/java/org/thoughtcrime/securesms/conversation/ConversationOptionsMenu.kt), [`ConversationFragment.kt`](app/src/main/java/org/thoughtcrime/securesms/conversation/v2/ConversationFragment.kt)
- **Smart notification filtering & settings UI:** [`NotificationStateProvider.kt`](app/src/main/java/org/thoughtcrime/securesms/notifications/v2/NotificationStateProvider.kt), [`SoundsAndNotificationsEvent.kt`](app/src/main/java/org/thoughtcrime/securesms/components/settings/conversation/sounds/SoundsAndNotificationsEvent.kt), [`SoundsAndNotificationsSettingsState.kt`](app/src/main/java/org/thoughtcrime/securesms/components/settings/conversation/sounds/SoundsAndNotificationsSettingsState.kt), [`SoundsAndNotificationsSettingsViewModel.kt`](app/src/main/java/org/thoughtcrime/securesms/components/settings/conversation/sounds/SoundsAndNotificationsSettingsViewModel.kt), [`SoundsAndNotificationsSettingsScreen.kt`](app/src/main/java/org/thoughtcrime/securesms/components/settings/conversation/sounds/SoundsAndNotificationsSettingsScreen.kt)
- **Unlock Starred Messages & Better Search by default:** [`LabsValues.kt`](lib/storage/src/main/java/org/signal/storage/keyvalue/LabsValues.kt)
- **Rebranding & side-by-side package ID:** [`app/build.gradle.kts`](app/build.gradle.kts), [`app/src/main/res/values/strings.xml`](app/src/main/res/values/strings.xml), [`README.md`](README.md)

---

## Building Carlignal From Source

Should you wish to assemble your own copy rather than taking a stranger's word for it (a sensible policy in both cryptography and street-corner sausage purchases):

**Requirements:**
- JDK 21
- Android SDK (Platform `37.0`, Build Tools `36.0.0`, NDK `28.0.13004108`)

```bash
# Build the debug APK (outputs under app/build/outputs/apk/playProd/debug/)
./gradlew :Signal-Android:assemblePlayProdDebug

# Run Carlignal's unit tests
./gradlew :Signal-Android:testPlayProdDebugUnitTest --tests "org.thoughtcrime.securesms.carlignal.*"
```

---

## License & Attribution

Carlignal is an independent fork of [Signal-Android](https://github.com/signalapp/Signal-Android) by Signal Messenger, LLC, released under the **GNU Affero General Public License v3.0 (`AGPL-3.0-only`)**. See [LICENSE](LICENSE) and [NOTICE](NOTICE) for the full legal paperwork, which is considerably less amusing than the rest of this file, though rather more binding.

Carlignal is not affiliated with, endorsed by, or sponsored by Signal Messenger, LLC.
