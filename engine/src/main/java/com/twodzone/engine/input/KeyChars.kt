package com.twodzone.engine.input

import android.view.KeyEvent

/**
 * Maps Android key codes to printable characters (with shift), for use by
 * text-editing widgets and consoles.
 */
object KeyChars {

    private val SHIFTED_DIGITS = "!@#$%^&*()"

    fun charForKey(keyCode: Int, shift: Boolean): Char? {
        val c: Char = when {
            keyCode in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z ->
                'a' + (keyCode - KeyEvent.KEYCODE_A)

            keyCode in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 ->
                if (shift) SHIFTED_DIGITS[keyCode - KeyEvent.KEYCODE_0]
                else '0' + (keyCode - KeyEvent.KEYCODE_0)

            keyCode == KeyEvent.KEYCODE_SPACE -> ' '
            keyCode == KeyEvent.KEYCODE_TAB -> ' '
            keyCode == KeyEvent.KEYCODE_PERIOD -> if (shift) '>' else '.'
            keyCode == KeyEvent.KEYCODE_COMMA -> if (shift) '<' else ','
            keyCode == KeyEvent.KEYCODE_MINUS -> if (shift) '_' else '-'
            keyCode == KeyEvent.KEYCODE_EQUALS -> if (shift) '+' else '='
            keyCode == KeyEvent.KEYCODE_SLASH -> if (shift) '?' else '/'
            keyCode == KeyEvent.KEYCODE_SEMICOLON -> if (shift) ':' else ';'
            keyCode == KeyEvent.KEYCODE_APOSTROPHE -> if (shift) '"' else '\''
            keyCode == KeyEvent.KEYCODE_BACKSLASH -> if (shift) '|' else '\\'
            keyCode == KeyEvent.KEYCODE_LEFT_BRACKET -> if (shift) '{' else '['
            keyCode == KeyEvent.KEYCODE_RIGHT_BRACKET -> if (shift) '}' else ']'
            keyCode == KeyEvent.KEYCODE_GRAVE -> if (shift) '~' else '`'
            else -> return null
        }
        return if (shift && c in 'a'..'z') c.uppercaseChar() else c
    }
}
