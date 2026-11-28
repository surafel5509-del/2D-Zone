package com.twodzone.sample

import com.twodzone.engine.core.Locale

/**
 * Localization tables for the sample game (English + Amharic).
 */
object I18n {

    fun install() {
        Locale.addLanguage(
            "en", mapOf(
                "subtitle" to "A COMPLETE 2D GAME ENGINE - FROM SCRATCH IN KOTLIN",
                "play" to "PLAY",
                "editor" to "EDITOR",
                "quit" to "QUIT",
                "resume" to "RESUME",
                "paused" to "GAME PAUSED",
                "complete" to "LEVEL COMPLETE!",
                "again" to "PLAY AGAIN",
                "menu" to "MENU",
                "score" to "SCORE",
                "coins" to "COINS",
                "best" to "BEST",
                "save" to "SAVE",
                "reset" to "RESET",
                "erase" to "ERASE",
                "lang" to "LANG: EN",
                "newbest" to "NEW BEST!"
            )
        )
        Locale.addLanguage(
            "am", mapOf(
                "subtitle" to "በኮትሊን ከመሠረት የተሠራ ሙሉ የ2D ጨዋታ ሞተር",
                "play" to "ጨዋታ",
                "editor" to "አራስተኛ",
                "quit" to "ውጣ",
                "resume" to "ቀጥል",
                "paused" to "ጨዋታው ቆመል",
                "complete" to "ጨዋታው ተጠናቋል!",
                "again" to "እንደገና ጨዋታ",
                "menu" to "ዋና ገጽ",
                "score" to "ውጤት",
                "coins" to "ሰكة",
                "best" to "ምርጥ ውጤት",
                "save" to "አስቀምጥ",
                "reset" to "ዳግም አስጀምር",
                "erase" to "ሰርዝ",
                "lang" to "ቋንቋ: አማ",
                "newbest" to "አዲስ ምርጥ!"
            )
        )
    }
}
