# Setting up the "Light Macros" Shortcut

The Light Phone's SYNC screen shows a QR code. Scanning it with your iPhone camera opens a
`shortcuts://` link that runs a Shortcut named **Light Macros** and passes it text like:

```
LM1;2026-12-16,1820,140.5,190,60.2;2026-12-17,640,52,40,21
```

That's `LM1` (the format version), then one `date,kcal,protein,carbs,fat` group per day, separated
by `;`. The Shortcut writes each number to Apple Health as a sample dated noon on that day.

> These steps haven't been tested on a phone yet. Action names can differ slightly between
> iOS versions.

## Build the Shortcut

In the Shortcuts app, tap **+**, name it exactly **Light Macros**, and add these actions:

1. **Split Text**: split *Shortcut Input* by **Custom** `;`
2. **Repeat with Each** item in *Split Text*. Inside the loop:
   1. **If** *Repeat Item* **does not contain** `LM1` (this skips the header)
   2. **Split Text**: split *Repeat Item* by **Custom** `,`
   3. **Get Item from List**: **Item At Index** `1` → **Get Dates from Input** →
      **Adjust Date**: add `12` hours → **Set Variable** `Day`
   4. **Get Item from List**: index `2` of the split → **Log Health Sample**:
      type **Dietary Energy**, value = *Item from List*, unit **kcal**, date = *Day*
   5. Same with index `3` → **Log Health Sample**: **Protein**, **g**, date = *Day*
   6. Same with index `4` → **Log Health Sample**: **Carbohydrates**, **g**, date = *Day*
   7. Same with index `5` → **Log Health Sample**: **Total Fat**, **g**, date = *Day*
   8. **End If**
3. **End Repeat**
4. *(Optional)* **Show Notification**: "Synced to Health"

Open the Shortcut's settings (the **ⓘ** icon) and make sure it accepts **Text** as input.

## First run

1. On the Light Phone, log something and open **SYNC**.
2. Point the iPhone camera at the QR code and tap the Shortcuts banner.
3. iOS asks once for permission to write to Health. Allow every nutrient type.
4. Check Health → Browse → Nutrition → Dietary Energy for the new samples.
5. On the Light Phone, tap **DONE**.

If you tap DONE without scanning, those entries won't be offered again. If a scan fails, just
back out without tapping DONE and try again.

## Getting the data into MacroFactor

In MacroFactor, turn on reading nutrition from Apple Health in its data source settings. We
haven't confirmed yet how MacroFactor treats daily totals that come from another app, so do a
test sync with one day first.
