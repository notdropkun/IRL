# Third-Party Notices

## Bundled Fonts

### Bricolage Grotesque (`app/src/main/res/font/irl_bricolage_grotesque.ttf`)
- Source: https://github.com/google/fonts/tree/main/ofl/bricolagegrotesque
- SHA-256: `413E7357809DDD12FD80A96A8A396DE0E401638D4ACD3CB3E37532F0472AC682`
- Copyright 2022 The Bricolage Grotesque Project Authors (https://github.com/ateliertriay/bricolage)
- License: SIL Open Font License, Version 1.1 (full text at `assets/fonts/bricolage_grotesque_ofl.txt`)

### Space Grotesk (`app/src/main/res/font/irl_space_grotesk.ttf`)
- Source: https://github.com/google/fonts/blob/main/ofl/spacegrotesk/SpaceGrotesk%5Bwght%5D.ttf (upstream: https://github.com/floriankarsten/space-grotesk)
- SHA-256: `ACAD6DE1FC93436F5C0F1F4137751EF04F1AEA3063E7036535970FFCFBD79F72`
- Copyright 2020 The Space Grotesk Project Authors (https://github.com/floriankarsten/space-grotesk)
- License: SIL Open Font License, Version 1.1

### Manrope (`app/src/main/res/font/irl_manrope.ttf`)
- Source: https://github.com/google/fonts/blob/main/ofl/manrope/Manrope%5Bwght%5D.ttf (upstream: https://github.com/googlefonts/manrope)
- SHA-256: `3AE11C49DB0455A3CC33E37D380F20FDB8C7F8B41DC07625C177E3D87A9D6AE6`
- Copyright 2018 The Manrope Project Authors (https://github.com/googlefonts/manrope)
- License: SIL Open Font License, Version 1.1

### Inter (`app/src/main/res/font/irl_inter.ttf`)
- Upstream: https://github.com/rsms/inter
- SHA-256: `29160A80FF49DDCAB2C97711247E08B1FAB27A484A329CE8B813D820DC559031`
- Copyright 2020 The Inter Project Authors (https://github.com/rsms/inter)
- License: SIL Open Font License, Version 1.1 (full text at `app/src/main/assets/licenses/Inter-OFL.txt`)

```text
SIL OPEN FONT LICENSE Version 1.1 - 26 February 2007

PREAMBLE
The goals of the Open Font License (OFL) are to stimulate worldwide
development of collaborative font projects, to support the font creation
efforts of academic and linguistic communities, and to provide a free and
open framework in which fonts may be shared and improved in partnership
with others.

The OFL allows the licensed fonts to be used, studied, modified and
redistributed freely as long as they are not sold by themselves. The
fonts, including any derivative works, can be bundled, embedded,
redistributed and/or sold with any software provided that any reserved
names are not used by derivative works. The fonts and derivatives,
however, cannot be released under any other type of license. The
requirement for fonts to remain under this license does not apply
to any document created using the fonts or their derivatives.

DEFINITIONS
"Font Software" refers to the set of files released by the Copyright
Holder(s) under this license and clearly marked as such. This may
include source files, build scripts and documentation.

"Reserved Font Name" refers to any names specified as such after the
copyright statement(s).

"Original Version" refers to the collection of Font Software components as
distributed by the Copyright Holder(s).

"Modified Version" refers to any derivative made by adding to, deleting,
or substituting -- in part or in whole -- any of the components of the
Original Version, by changing formats or by porting the Font Software to a
new environment.

"Author" refers to any designer, engineer, programmer, technical
writer or other person who contributed to the Font Software.

PERMISSION & CONDITIONS
Permission is hereby granted, free of charge, to any person obtaining
a copy of the Font Software, to use, study, copy, merge, embed, modify,
redistribute, and sell modified and unmodified copies of the Font
Software, subject to the following conditions:

1) Neither the Font Software nor any of its individual components,
in Original or Modified Versions, may be sold by itself.

2) Original or Modified Versions of the Font Software may be bundled,
redistributed and/or sold with any software, provided that each copy
contains the above copyright notice and this license. These can be
included either as stand-alone text files, human-readable headers or
in the appropriate machine-readable metadata fields within text or
binary files as long as those fields can be easily viewed by the user.

3) No Modified Version of the Font Software may use the Reserved Font
Name(s) unless explicit written permission is granted by the corresponding
Copyright Holder. This restriction only applies to the primary font name as
presented to the users.

4) The name(s) of the Copyright Holder(s) or the Author(s) of the Font
Software shall not be used to promote, endorse or advertise any
Modified Version, except to acknowledge the contribution(s) of the
Copyright Holder(s) and the Author(s) or with their explicit written
permission.

5) The Font Software, modified or unmodified, in part or in whole,
must be distributed entirely under this license, and must not be
distributed under any other license. The requirement for fonts to remain
under this license does not apply to any document created using the fonts
or their derivatives.

TERMINATION
This license becomes null and void if any of the above conditions are
not met.

DISCLAIMER
THE FONT SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND,
EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO ANY WARRANTIES OF
MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT
OF COPYRIGHT, PATENT, TRADEMARK, OR OTHER RIGHT. IN NO EVENT SHALL THE
COPYRIGHT HOLDER BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY,
INCLUDING ANY GENERAL, SPECIAL, INDIRECT, INCIDENTAL, OR CONSEQUENTIAL
DAMAGES, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING
FROM, OUT OF THE USE OR INABILITY TO USE THE FONT SOFTWARE OR FROM
OTHER DEALINGS IN THE FONT SOFTWARE.
```

## UI Micro-interaction & Glass Design References
- Glass rendering & optical depth inspiration: `Kyant0/AndroidLiquidGlass`, `saratlse/LiquidGlassAndroid`, `alexburlis/glassyui`, `bilalgursen/liquid-glass`. All rendering in IRL is original native Kotlin/Jetpack Compose/AGSL with no copied third-party code.
- Micro-interaction inspiration: React Bits (`https://reactbits.dev/get-started/index`, `https://github.com/DavidHDev/react-bits/blob/main/LICENSE.md`). All Compose animations in IRL are original native Kotlin implementations.
- Sound Lab (`https://www.reactbits.dev/tools/sound-lab`): Published MIT + Commons Clause License Condition v1.0 (`Copyright (c) 2026 David Haz`) allows exported audio files inside personal or commercial applications, websites, or products, and prohibits standalone redistribution of exports, tools, or components. All nine bundled UI audio files (`app/src/main/res/raw/irl_*.wav`) were exported from Sound Lab at default tuning; see `docs/SOUND_ASSETS.md` for SHA-256 hashes and provenance.
- Bundled reaction images & professional illustrations: See `docs/IMAGE_PACKS.md` and `app/src/main/assets/irl_reaction_photo_credits.txt`.
