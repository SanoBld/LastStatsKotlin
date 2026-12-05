# Changelog

<!--
  HOW TO USE THIS FILE

  Before triggering a release (pushing a tag OR running the release
  workflow manually), add a new section at the TOP of this file.

  The heading must match the git tag EXACTLY:
    - stable release -> ## v2.8.0
    - beta release   -> ## v2.8.0-beta   (the "-beta" suffix must be included)

  Example:

      ## v2.8.0-beta
      - New weekly stats feature (testing)
      - Fixed an Android display bug

      ## v2.8.0
      - Weekly stats
      - Bug fixes

  The release.yml workflow reads this file, extracts only the text under
  the heading that matches the version being released, and inserts it
  into the GitHub release notes automatically.

  Commit (and push) this file BEFORE creating the tag or running the
  workflow manually — otherwise the workflow won't see the new entry yet
  and will show a fallback message instead.
-->


## fix24
- Update: the app no longer crashes when the download reaches 100 % (the package is now written to disk in small pieces instead of being held twice in memory; any failure ends on the "failed" sheet).
- Windows: same Inno Setup installer as the Flutter app (per user, silent update, reopens the app). The old setup stayed open in the Task Manager because the updater's switches were not understood.
- Windows, macOS, Linux: "Material You" now follows the accent colour of the system, and keeps following it while the app is open.
- Recap on computer: the songs and the pack sound are heard again (local files were opened with an invalid address on Windows, and the WAV sound was sent to the MP3 decoder). Fades and the loop blend work.
- Welcome tour: step 1 connects the other service (Last.fm or ListenBrainz) and offers the merge right away; the pop-up after the login is gone.
- Service choice: the Last.fm card showed an empty pill; it now says "Paid API" and an empty pill is never drawn.
- Appearance: the note under "Color from music" is plain text under the group instead of a small card.
- Release notes list the desktop files.

## fix23
- Friends of Last.fm and ListenBrainz together (option in Connections): a friend only on the second service is shown with its tag and its page reads that service.
- Same name on both services: the app asks whether it is the same person (yes links them, no is remembered).
- Manual link from a friend's page ("Link to a ListenBrainz / Last.fm account"), or unlink.
- Connections: the two-service options in one settings group; merge page years shown as settings rows.
- Recap: the hero background choice is kept between visits.
- Links and friend choices are saved in backups.

## fix22
- Spotify login: white page while it loads, and the reason is shown when the page cannot load.
- First login: option to use your own Last.fm API key and secret (the built-in key stays the default).
- Connections: both services on the same level (banner when both are on, merge, disconnect the second one, merge switch moved here from the API page).
- Account page: the second service's profile under the main one.
- Merge: the analysis runs in the background with a progress notification and a "done" notification.
- ListenBrainz mode: artist, album and song facts (listeners, plays, bio, tags) also come from Last.fm with a built-in key.
- Shares (recap, detail, charts, achievements, profile): cards taller than the screen are no longer cut.
- Floating nav bar: only a fade, no solid band; tab pages end with room for the bar (the calendar is no longer hidden).
- Music calendar: whole-pixel cells, the last column is no longer cut.
- Backup: the second service's account is saved with the logins.

## fix19
- Spotify login: the web page opens in its own full screen window (it stayed blank inside the animated page).
- Connections page: the second service (ListenBrainz or Last.fm) has its own card (connect, then merge); removed from the API page.
- Track pages: no more visualiser or wave; the progress fill glides smoothly.
- Recap: real loading before the story (all pictures and songs downloaded, songs kept in temporary files until the story closes), crossfade into the content.
- Recap share: your photo / the #1 picture takes the app's image shape.
- Recap: "What links you" scales to fit; the pack's foil no longer jumps when its loop restarts; the top player shows the cover in a plain circle.
- Friend pages: title no longer under the back and star buttons; loader centred, then the page fades in.
- Startup page: ListenBrainz can be picked as a link platform.

## fix18
- Recap share: the card packs now show in the shared picture.
- Recap: public numbers explained in plain words (listeners, total plays, average per listener vs you).
- Share cards: one header for all, smaller #1 picture so #5 is no longer squeezed, names in the accent colour, new profile card.
- Song loop: the next copy is loaded early and really mixed with the end (the second player no longer steals the audio focus and stops the first).
- Spotify videos: the hidden Spotify page gets a size and its timers woken up, so the token comes.
- Connecting a service proposes the other one; after connecting it, an offer to merge both histories.

## fix17
- Friend pages: albums as a list (no more odd 2-by-2 grid); tap the picture for the 3D card with a QR code; share with QR (app, web or none).
- QR codes are now made in the app (new encoder), so the QR scanner has something to scan.
- News: "Read all" button with its label.
- Track pages: wavy progress edge and dancing bars while the song plays.
- Bios: Wikipedia first for artists and albums, then Last.fm; translated on their own into the app language.
- Artwork colours: texts no longer keep the app's colour (album durations, sources).
- Recap: #1 song vs the world and "hidden gem" slides; real paper-tear sound; the pack's top strip moves with the music.
- Recap share: 9:16 cards to swipe (summary, profile, top artists, tracks, albums), background choices per card; picking a colour in Style now works.
- Floating nav bar: the fade sits under the bar.

## fix14
- Recap: option "Couleurs de la pochette" (⋮), on by default; gate screen colour per year.
- Recap: loop crossfade at constant level; sealed pack without background/music, open sound, #1 card plays its song.
- Recap: new slide with public Last.fm stats of your #1 artist; "Ce qui vous lie" avatars in circles.
- Recap: final share redesigned (picture, top 5 artists | top 5 tracks, hours, scrobbles, album, streak), centred.
- Settings: connect Last.fm + ListenBrainz, merge page that analyses both histories and adds selected years.
- Recap: play/pause badge of the top disc no longer cut.
- Track pages: play pill shows a light sweep and an expressive loading shape while the song loads.
- Android 16 native progress notifications; floating nav bar with a soft fade instead of the white bar.

## v5.0.0

### Highlights
- LastStats is now written in Kotlin with Compose Multiplatform: native Android, Windows, macOS, Linux and iPhone apps from one code base
- Material 3 Expressive design with light, dark and pure black (AMOLED) themes

### Design (Material 3 Expressive)
- New floating tab bar, as in Tomato: a vibrant pill with round toggle buttons; the selected tab grows and shows its name
- Pushed pages (settings, achievements, compatibility…) now use the large flexible top app bar: the big title shrinks into the bar while scrolling
- Settings home on phones is a list of connected rows (segmented list), with larger touch targets and no cut titles
- Expressive title font: display and headline texts use wide, heavy and rounded cuts of Google Sans Flex (variable font)
- Pure black (AMOLED) theme fixed: only the page background is black now; cards, chips, buttons, sheets and menus keep a dark tinted tone instead of disappearing
- Artist, album and track pages: a top bar with the title appears once the picture has scrolled away; the play button is now the filled main action; the selected period chip stays visible
- Rankings podium: rounded steps with the rank number, first place in the accent colour
- Friends on the dashboard: the card takes the accent colour while the friend is listening, with a status dot and "Listening" / "Offline"

### New
- Full screen picture: a Sources sheet (where scrobbles, artwork, audio preview and animated cover come from) and the play tier with the progress to the next one
- Year recap: "Your first song of the year" slide (date and time) and "Your music status" slide (soul mate, love triangle, explorer or loyal)
- Music compatibility: tap a shared artist, track or album to compare both play counts side by side, with a short takeaway
- Switching between Last.fm and ListenBrainz with a saved history now asks what to do with it: send it to ListenBrainz, merge it, or start fresh
- Year recap: collectible card packs for your top artists, tracks and albums; drag the top of the pack to open it, then tap a card to see its plays, share of the year, first listen and favourite track or month
- Sign in: new "Both services" choice, in three steps (Last.fm account, ListenBrainz token, main service and history merge)
- Sign in with Last.fm: only your username is needed, the app uses its built-in API key
- What's new: when the news cannot be loaded, a message and a Retry button are shown
- Year recap rebuilt like the original app: "Ready for your year?" screen with a "Let's go" button, the year in dancing shapes, teasers that move on by themselves, suspense before the total (rolling digits) and before your music status, a "What links you" slide with your music twin, vertical swipes, a spinning disc for the song that plays, a ⋮ menu (share, background) and Material shapes floating on the edges
- Year recap: the song is chosen like in the original app and never repeats (the top artist, track and album cards no longer play the same song); a sealed pack keeps the previous song until its #1 card turns, then the card's song starts with confetti; tapping another card plays its song
- Year recap: the background choice (full screen, band, none) now applies to every slide; the year recap opens from December 1st; on January 1st at midnight a bubble pops on the Dashboard
- Colour styles: Metrolist's palettes added (Dynamic, Expressive, Rainbow, Fruit salad, Content, Grey) next to the original ones, in a bubble menu with a preview of each palette; settings choices open in the same bouncy bubble menu
- App icon: the two Nothing icons (black and white, with the red dot) are back; Nothing fonts (Ndot 57, Ndot 55, NType 82) are back in the font list
- Buttons groups everywhere (rankings, day/week/month recap, compatibility, artist page): the chosen one grows with its label, the others shrink to their icon
- Achievements redone in Material 3 Expressive: categories in a grid of equal cards that pop in, wavy progress lines that fill with a spring, a header card on each category page
- Pages open like Metrolist: they grow from where they were tapped with a light springy overshoot and shrink back there; the page below shrinks a little instead of sliding away
- Lists (rankings, favourites, folders): rows slide to their new place when the list changes
- Day, week and month recaps restyled in Material 3 Expressive (button groups, rolling count, spring bars)
- Charts: thicker trend line; days intensity shows the record day (also in the shared picture)
- Profile pages look like the artist, album and track pages
- FAQ: new questions (year recap, colours, 3D card) and answers updated for this version
- Year recap card packs redone like the original: shiny sealed pack ("LASTSTATS 2025", "Collectible cards N°1–5"), cut along the top with a finger, cards #5 to #2 dealt face down and turned, #1 trembles then flips (Legendary, Epic, Rare)

- Bottom bar: the classic navigation bar is back (refreshed: tinted bar, pill indicator, small pop on the selected icon); the floating tab bar is now an option in Appearance > Navigation bar
- Shapes: every cover, avatar and badge shape now comes from Google's official Material 3 Expressive shape library (MaterialShapes); press effects morph smoothly from the circle to the cookie
- Page transitions follow the Material shared axis: the old page fades out before the new one fades in, so two pages no longer show on top of each other
- Year recap: fixed the loading that never ended ("Your recap is coming")
- "For you": cleaner loading card; friends without a play count no longer show "0 plays"
- Artist, album and track pages: a title too long for its bubble now scrolls by itself; your play count no longer stays on a loader (capped, with the count from the item info as a fallback)
- Loading lists (rankings and others): only the pulsing skeleton, no spinner on top

### API keys
- No Last.fm key is written in the code any more: the built-in keys come from the GitHub secrets LS_KEYS (keys) and LS_SECRETS (shared secrets, same order), used by every build workflow
- Built-in keys can now turn on favourites without typing a secret

### Fixes
- Day, week and month recaps showed "No results" (ListenBrainz and slow networks): they are now built from the history saved on the device, after a quick sync
- Year recap stayed on "Your recap is coming" forever: the saved history is used at once, and the progress bar no longer looks frozen
- Lyrics: the "Read more" button no longer covers the first lines
- Dashboard: recent tracks now show their artwork, and the favourites count no longer shows 0 at start
- Markdown tables (update notes) have rounded corners and a visible header in the black theme
- Year recap showed raw text keys (yr_st_loyal, yr_pack_title…): every missing text is now translated in the 10 languages
- History: tabs no longer cut their labels on small screens (only the selected one keeps its label), and the list no longer slides over the header
- Dashboard: removed the "This week / This month" cards; the greeting no longer runs under the bell, and the bell has a real badge
- API page: smaller top bar and connected buttons instead of the old underlined tabs
- Year recap crashed when tapping the year (two scroll areas inside each other): the years now open in a bubble menu
- 3D card: smooth tilt (one smoothing loop, filtered sensor, slow re-centring), the finger leans it from where it is, a drag no longer flips it, a holographic foil follows the tilt; playing a preview no longer crashes (safer player and glow)
- Dashboard: the profile picture and friends' pictures use their Material You shape only (no circle); stat cards all have the same height; global trends no longer show the same artist everywhere (one entry per artist, weekly Last.fm chart)
- Black (OLED) theme: dark cards get a thin outline so their edges show
- Long page titles (Achievements, Music compatibility) are no longer cut
- Year recap: a short swipe (or a quick flick) changes slide, no need to drag half the screen
- Year recap: the music fades in, and when a slide stays longer than the 30 s preview the song loops with a fade out / fade in; a slide whose song has no preview keeps the previous song instead of going silent; a slide without a cover shows the artist's picture
- Year recap: vibrations can be turned off in the ⋮ menu; the Share button sits at the top in the middle; clearer play / pause disc (bigger, progress ring, play / pause badge)
- Year recap summary card fits again with a large system font (same size as the shared picture); its header is centred
- Shared pictures: title, footer and content centred; stat tiles always fit their text
- Artist page: popular tracks, latest songs and top albums show their pictures
- Licences: full open-source page (app, every library, fonts, code and design credits, data sources with their terms), updated legal notice and NOTICE file
- Artist, album and track pages show their sources at the bottom (data, cover, preview, animated cover, lyrics, bio), like the original app; the 3D card back and the share picture show them too
- Friend profile: back and favourite star glued top left, like the original app
- Now playing card: the cover is looked up when Last.fm sends none, so it shows (and "Colour from the music" gets a colour)
- Track player: the progress fills the whole button again
- Colours from the artwork: detail pages (and their 3D card) now really take their colours from the cover; "Colour from the music" now really follows the cover of the song playing (both options did nothing before)
- Track player redone in Material You: tonal at rest, the accent colour while it plays, with a label (Play preview / Pause); the link buttons above are smaller so the player stays on screen
- 3D card on track pages: its play button no longer draws a shadow on the cookie outline (main suspect of the crash when the card opens)
- Lyrics unroll smoothly when opened and roll back up when closed
- Friend profile pages built exactly like the artist, album and track pages: same hero and fade, type pill, title bubble, solid body, the same top bar when scrolling, favourite star at the top right
- Year recap: the shapes and the vibrations follow the beat of the song (loudness and tempo read from the MP3, as in the original app); vibrations only on clear beats; the floating shapes stay over a full-screen picture, see-through
- 3D card on track pages: the moving cover's player is fully guarded (released players, wrong thread), which crashed the app
- Track page: the heart uses the official M3 circle / cookie shapes, and the play button shows its progress as a thin line instead of a lighter block; long titles scroll smoothly (marquee)
- Friend profile pages: solid page colour under the header, solid rows with real artist and track pictures, a bar behind the back button when scrolling (same look as the artist, album and track pages)
- Profile pictures (Settings, Account, profile menu) use their Material You shape only, no circle or squeezed cookie
- Startup page: the music platform block takes the full width; info notes are easier to read
- About: the licences line no longer mentions Flutter
- Vibrations use the phone's vibrator (tick, click, heavy click), so they are felt even when the system touch vibration is weak or off; the card packs use them too
- Downloads: the app asks for the notification permission before a download so its progress shows
- Theme export now includes the font (custom one too), the floating navigation bar and the dashboard moving covers
- Pictures already loaded at another size show at once instead of reloading
- Shares (artist/album/track, recaps, year recap, charts, achievements): the picture is taken once every cover has loaded, with animations already finished (no more grey placeholders or half-drawn charts)
- Data cache: Last.fm answers are kept (5 min for your profile and friends, 15 min for your tops, 3 h for charts, 12 h for artist/album/track pages), so opening a page again is instant; two pages asking the same thing share one download; offline or on error the last answer is shown; pull to refresh always downloads fresh data

## v4.6.0

### Highlights
- Much smoother app: heavy calculations no longer freeze the interface
- Opening a year recap or the charts page on a big history is now fluid

### Performance
- Year recap: the whole calculation now runs in the background instead of on the interface thread, with the same results as before
- Year recap: merged and split artists and titles, day labels and song names are computed once instead of once per scrobble, and dates are built only once (the recap is noticeably faster on big histories)
- Charts: top artists and albums and the listening habits (hours and weekdays) over all years are calculated in the background
- Charts: the "All time" monthly and calendar data are kept in memory and rebuilt only when your history changes, instead of at every redraw
- Last.fm and ListenBrainz: large answers (long scrobble pages, big lists) are now decoded in the background, so loading them no longer freezes the interface
- Profile pictures are decoded at a smaller size, which saves memory and smooths scrolling
