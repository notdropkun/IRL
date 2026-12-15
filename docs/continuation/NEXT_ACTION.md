# Next Action

1. Begin **Phase 1 completion**:
   - Bundle Space Grotesk & Manrope `.ttf` fonts + SIL OFL 1.1 notice locally (`app/src/main/res/font/`) and apply in Gravity Forge / reveal typography (`DESIGN_LOCK.md` & `ASSETS.md`).
   - Implement the missing Motion / Touch items from `DESIGN_LOCK.md` (`Elastic + touch Glare` on header/dock, `GradualBlur` at scroll boundaries, `CountUp`, `SplitFlap`, interactive staggered `WeekCard` touch-selectable bars, `Magic Bento + Holo Card` rank hero, `Metallic Paint` emblem sheen, `BlurText` mascot caption, `AnimatedList` Settings/FAQ, `AnimatedContent` recap, `ClickSpark` task completion, `StarBorder` celebration).
   - Align 48dp header control sizing and clean `RankShareCard` / `RankEmblem` center rendering (`core_hole` silhouettes without overlapping numeral text).
   - Add automated Compose regression tests for the new interactive/motion behaviors.
