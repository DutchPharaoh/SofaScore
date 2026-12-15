# Sofascore Patches (DutchPharaoh)

> [!IMPORTANT]
> **This repository has moved.** These patches are now part of **[DutchPharaoh Patches](https://github.com/DutchPharaoh/DutchPharaoh-Patches)**, together with the Waze and Gearslip patches.
> This repository is no longer updated. In Morphe Manager, remove this source and add `https://github.com/DutchPharaoh/DutchPharaoh-Patches` instead:
>
> <a href="https://morphe.software/add-source?github=DutchPharaoh/DutchPharaoh-Patches&name=DutchPharaoh%20Patches"><img src="https://raw.githubusercontent.com/DutchPharaoh/DutchPharaoh-Patches/main/.github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48"></a>

[Morphe](https://morphe.software) patches for **Sofascore 26.11.23** (version code 261123002), package `com.sofascore.results`.

For Sofascore 26.11.09 or 26.11.03, use release [v1.2.0](https://github.com/DutchPharaoh/SofaScore/releases/tag/v1.2.0).

## Patches

| Patch | Description |
|---|---|
| **Show team logos in full standings** | In *Standings*, the compact view shows the club logo before the team name, but the full view (P, W, D, L, goals, points) and the form view drop it. Sofascore only shows the logo there when the table is at least 580dp wide, which in practice means tablets. This patch shows it in every view. The header row is adjusted the same way, so the columns stay lined up. |
| **Show goal difference in full standings** | Adds the goal difference column (*Diff*) after the goals column in the full view, as in the compact view. Sofascore drops it there for football (it only keeps it for handball, rugby, water polo, basketball and baseball). The column is only shown when the table has goal-difference data; the header row uses the same column list. The values shrink their text (8–12sp) to fit, so the table does not scroll sideways. Column titles are kept on one line, so a title such as *PTS* shrinks a little instead of wrapping to *PT / S* (in the Compose table of the standings tab, `tmm.c` in 26.11.23, by setting `softWrap = false`, `maxLines = 1` and an auto-size of 6–12sp on the title `Text`). |

### How it works

Since 26.11.23 the standings tab is drawn with Compose. Its table (`jmm.invoke` in 26.11.23) computes `showLogo = maxWidth >= 580.dp`; the patch changes that `580f` into `0f`, so the rows show the logo and the header keeps the 32dp for it. The method is found by the `580f` literal followed by the `Dp` compare and `if-ltz`.

Other screens still use the older view-based table. There the row binder (`ha9.F` in 26.11.23) loads the logo with a static `(ImageView, int)` call and then, in the full and form views, calls `logo.setVisibility(GONE)`. The patch sets the logo back to `VISIBLE` right after both of those calls. The header binder (`ha9.E`) makes the team-name column `logoSpace + 108` dp wide, where `logoSpace` is 32 only in the compact view; the patch replaces that sum with the constant 140, so the columns line up. Both methods are found by their shape (static, parameter types) and a string (`"OTL"` for the row, `"#"` for the header), and the patch fails if it does not find exactly two GONE calls and one `+108`.

For the goal difference, the patch removes the `column == SCORE_DIFF -> skip` branch in the method that builds the column lists (`nnm.invokeSuspend` in 26.11.23), found by its `Set.contains` / `if-eq` instruction pattern and the strings `" - "`, `"AFC East"` and `"NFC West"`.

On a very narrow screen with many columns, the logo takes 32dp from the team name; the team name keeps its minimum width of 108dp.

## Use

1. Download Sofascore **26.11.23** from APKMirror (any variant, it is an `.apkm` bundle).
2. In Morphe Manager: *Sources → + → Remote*, enter `github.com/DutchPharaoh/SofaScore`.
3. Patch Sofascore with *Show team logos in full standings* and *Show goal difference in full standings*.

## Build

```
./gradlew :patches:buildAndroid
```

Needs a GitHub token with `read:packages` (`GITHUB_ACTOR`/`GITHUB_TOKEN` or `gpr.user`/`gpr.key`) for the Morphe Gradle plugin. GitHub Actions (`.github/workflows/build.yml`) builds the `.mpp` on every push and publishes a release from `main`.

Based on the [Morphe patches template](https://github.com/MorpheApp/morphe-patches-template) (GPLv3).
