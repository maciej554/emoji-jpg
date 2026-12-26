package com.example.ime

object UnicodeEmojiData {
  val smileys: List<String> = listOf(
    "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂",
    "🙂", "🙃", "😉", "😊", "😇", "🥰", "😍", "🤩",
    "😘", "😋", "😛", "😜", "🤪", "🤨", "🧐", "🤓",
    "😎", "🥳", "😏", "😒", "😞", "😔", "😟", "😕",
    "🙁", "😣", "😖", "😫", "😩", "🥺", "😢", "😭",
    "😤", "😠", "😡", "🤬", "🤯", "😳", "🥵", "🥶",
    "😱", "😨", "😰", "🤗", "🤔", "🤭", "🤫", "🤥",
    "😐", "😑", "😬", "🙄", "😮", "😲", "🥱", "😴",
    "🤤", "😪", "🤧", "🤒", "🤕", "🤑", "🤠", "🤡",
    "👻", "💀", "👽", "🤖", "💩", "😺", "😸", "😹",
  )

  val gesturesAndHearts: List<String> = listOf(
    "👍", "👎", "👏", "🙌", "👐", "🤲", "🤝", "🙏",
    "✌️", "🤞", "🤟", "🤘", "👌", "🤌", "🤏", "👈",
    "👉", "👆", "👇", "☝️", "✋", "🤚", "👋", "🤙",
    "💪", "🫶", "❤️", "🧡", "💛", "💚", "💙", "💜",
    "🖤", "🤍", "🤎", "💔", "❣️", "💕", "💞", "💓",
    "💗", "💖", "💘", "💝", "🔥", "✨", "⭐", "🌟",
    "💥", "💯", "🎉", "🎊", "🎈", "🎁", "🏆", "👑",
  )

  val polishDiacritics: List<String> = listOf(
    "ą", "ć", "ę", "ł", "ń", "ó", "ś", "ź", "ż",
  )

  val accentMap: Map<Char, List<String>> = mapOf(
    'a' to listOf("ą"),
    'c' to listOf("ć"),
    'e' to listOf("ę"),
    'l' to listOf("ł"),
    'n' to listOf("ń"),
    'o' to listOf("ó"),
    's' to listOf("ś"),
    'z' to listOf("ź", "ż"),
  )

  val allQuickUnicode: List<String> = smileys + gesturesAndHearts
}
