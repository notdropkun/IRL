package com.irl.app.platform

import androidx.annotation.DrawableRes
import com.irl.app.R
import com.irl.app.data.NotificationPersonality

internal val starterReactionImages = listOf(
    licensedReaction(
        "not_impressed", "Not Impressed", R.drawable.irl_meme_not_impressed, "starter",
        setOf(MessageEvent.APP_USAGE, MessageEvent.APP_RETURN), "side-eye",
        "Pete Souza", "Public domain",
        "https://commons.wikimedia.org/wiki/File:Barack_Obama_with_artistic_gymnastic_McKayla_Maroney.jpg", "https://creativecommons.org/publicdomain/mark/1.0/",
    ),
    licensedReaction(
        "mic_drop", "Obama Mic Drop", R.drawable.irl_meme_mic_drop, "starter",
        setOf(MessageEvent.TASK_COMPLETED, MessageEvent.WEEKLY, MessageEvent.ACHIEVEMENT), "mic drop",
        "The White House", "Public domain",
        "https://commons.wikimedia.org/wiki/File:Barack_Obama_Mic_Drop_2016.jpg", "https://creativecommons.org/publicdomain/mark/1.0/",
    ),
    licensedReaction(
        "grumpy_cat", "Grumpy Cat", R.drawable.irl_meme_grumpy_cat, "starter",
        setOf(MessageEvent.APP_USAGE, MessageEvent.APP_RETURN), "side-eye",
        "Gage Skidmore", "CC BY-SA 2.0",
        "https://commons.wikimedia.org/wiki/File:Grumpy_Cat_(14556024763)_(cropped).jpg", "https://creativecommons.org/licenses/by-sa/2.0",
    ),
    licensedReaction(
        "honest_work", "It’s Honest Work", R.drawable.irl_meme_honest_work, "starter",
        setOf(MessageEvent.TASK_COMPLETED, MessageEvent.WEEKLY, MessageEvent.ACHIEVEMENT), "small win",
        "Dianne Johnson / USDA", "Public domain",
        "https://commons.wikimedia.org/wiki/File:Ohio_farmer_David_Brandt.jpg", "https://creativecommons.org/publicdomain/mark/1.0/",
    ),
    licensedReaction(
        "samuel_johnson", "Samuel Johnson Squint", R.drawable.irl_meme_samuel_johnson, "starter",
        setOf(MessageEvent.SCREEN, MessageEvent.EXTENDED), "disbelief",
        "Joshua Reynolds", "Public domain",
        "https://commons.wikimedia.org/wiki/File:Samuel_Johnson_by_Joshua_Reynolds_2.png", "https://creativecommons.org/publicdomain/mark/1.0/",
    ),
    licensedReaction(
        "irritating_gentleman", "The Irritating Gentleman", R.drawable.irl_meme_irritating_gentleman, "starter",
        setOf(MessageEvent.SCREEN, MessageEvent.EXTENDED, MessageEvent.FOLLOW_UP), "side-eye",
        "Berthold Woltze", "Public domain",
        "https://commons.wikimedia.org/wiki/File:Berthold_Woltze_-_Der_l%C3%A4stige_Kavalier.jpg", "https://creativecommons.org/publicdomain/mark/1.0/",
    ),
    licensedReaction(
        "epic_smiley", "Epic Smiley", R.drawable.irl_meme_epic_smiley, "starter",
        setOf(MessageEvent.TASK_COMPLETED, MessageEvent.ACHIEVEMENT, MessageEvent.WEEKLY), "celebration",
        "East718; vector by Holly Cheng and Giro720", "CC BY-SA 3.0",
        "https://commons.wikimedia.org/wiki/File:Awesome_Face.svg", "https://creativecommons.org/licenses/by-sa/3.0",
    ),
    licensedReaction(
        "cheezburger", "2007 Cheezburger LOLcat", R.drawable.irl_meme_cheezburger, "starter",
        setOf(MessageEvent.TASK_CREATED, MessageEvent.ELAPSED, MessageEvent.FOLLOW_UP), "impatience",
        "Or Hiltch", "CC BY 2.0",
        "https://commons.wikimedia.org/wiki/File:I_can_has_cheezburger.jpg", "https://creativecommons.org/licenses/by/2.0",
    ),
)

internal val extendedReactionImages = listOf(
    licensedReaction(
        "moo_deng", "Moo Deng", R.drawable.irl_meme_moo_deng, "extended",
        setOf(MessageEvent.ELAPSED, MessageEvent.FOLLOW_UP, MessageEvent.SCREEN), "surprise",
        "MGR Online Video / เรื่องเด่นทั่วไทย", "CC BY 3.0",
        "https://commons.wikimedia.org/wiki/File:Moo_Deng_%E0%B8%AB%E0%B8%A1%E0%B8%B9%E0%B9%80%E0%B8%94%E0%B9%89%E0%B8%87_%282024-09-12%29_-_img_02.jpg", "https://creativecommons.org/licenses/by/3.0",
    ),
    licensedReaction(
        "big_floppa", "Big Floppa", R.drawable.irl_meme_big_floppa, "extended",
        setOf(MessageEvent.APP_RETURN, MessageEvent.APP_USAGE), "deadpan",
        "Prozhony", "CC BY-SA 4.0",
        "https://commons.wikimedia.org/wiki/File:Gregory_and_watermelon.jpg", "https://creativecommons.org/licenses/by-sa/4.0",
    ),
    licensedReaction(
        "pesto", "Pesto the Penguin", R.drawable.irl_meme_pesto, "extended",
        setOf(MessageEvent.TASK_CREATED, MessageEvent.TASK_COMPLETED, MessageEvent.ACHIEVEMENT), "celebration",
        "HoseIsFaucet", "CC BY-SA 4.0",
        "https://commons.wikimedia.org/wiki/File:Pesto_%28penguin%29_%28cropped%29.png", "https://creativecommons.org/licenses/by-sa/4.0",
    ),
    licensedReaction(
        "doge_snow", "Doge", R.drawable.irl_meme_doge_snow, "extended",
        setOf(MessageEvent.SCREEN, MessageEvent.EXTENDED, MessageEvent.APP_USAGE), "absurdity",
        "likeaduck", "CC BY 2.0",
        "https://commons.wikimedia.org/wiki/File:Doge_meme_example.jpg", "https://creativecommons.org/licenses/by/2.0",
    ),
    licensedReaction(
        "reluctant_bride", "The Reluctant Bride", R.drawable.irl_meme_reluctant_bride, "extended",
        setOf(MessageEvent.SCREEN, MessageEvent.EXTENDED, MessageEvent.APP_RETURN), "unimpressed",
        "Auguste Toulmouche", "Public domain",
        "https://commons.wikimedia.org/wiki/File:Toulmouche_Bride.jpg", "https://creativecommons.org/publicdomain/mark/1.0/",
    ),
    licensedReaction(
        "ducreux", "You, Specifically", R.drawable.irl_meme_ducreux, "extended",
        setOf(MessageEvent.APP_RETURN, MessageEvent.APP_USAGE), "pointing",
        "Joseph Ducreux", "Public domain",
        "https://commons.wikimedia.org/wiki/File:Joseph_Ducreux_-_Self-portrait_of_the_artist_as_a_mocker.jpg", "https://creativecommons.org/publicdomain/mark/1.0/",
    ),
    licensedReaction(
        "surfboard_otter", "Surfboard Otter", R.drawable.irl_meme_surfboard_otter, "extended",
        setOf(MessageEvent.SCREEN, MessageEvent.EXTENDED, MessageEvent.FOLLOW_UP), "unbothered",
        "U.S. Fish and Wildlife Service, Pacific Southwest Region", "Public domain",
        "https://commons.wikimedia.org/wiki/File:Sea_Otter_841.jpg", "https://creativecommons.org/publicdomain/mark/1.0/",
    ),
)
private fun licensedReaction(
    id: String, title: String, @DrawableRes resource: Int, pack: String, events: Set<MessageEvent>,
    reaction: String, author: String, license: String, source: String, licenseUrl: String,
) = NotificationImage(
    id, title, resource, "drawable-nodpi/irl_meme_$id.jpg", pack, NotificationImageCategory.REACTION,
    events, setOf(NotificationPersonality.CHAOTIC), setOf(reaction), setOf(reaction),
    source, author, license, licenseUrl,
)
