package com.uit.vocabbuilder.demo

data class DemoWord(
    val text: String,
    val phonetic: String,
    val partOfSpeech: String,
    val definition: String,
    val example: String,
    val known: Boolean = false,
    val favorite: Boolean = false,
)

/** Câu hỏi về [word]; người dùng chọn nghĩa của [chosenWord] (bằng [word] là trả lời đúng). */
data class DemoAnswer(val word: String, val chosenWord: String = word)

data class DemoQuiz(val hoursAgo: Long, val answers: List<DemoAnswer>)

/**
 * Bộ dữ liệu demo, khớp với số liệu trên bản thiết kế Figma:
 * - Sổ từ: 40 từ, 25 đã biết, 15 chưa nhớ, 6 yêu thích.
 * - Trắc nghiệm: 3 bài, đúng 22/30 (73%), 18 từ đã luyện; 8/10 cách đây 2 giờ, 6/10 hôm qua.
 * - Hay sai: ubiquitous 3/3, ephemeral 2/3.
 * - Tra gần đây: resilient, serendipity, vivid.
 *
 * DemoSeederTest kiểm tra các con số này; sửa dữ liệu thì chạy lại test.
 */
object DemoData {

    /** Mới lưu nhất trước. Từ ở dạng đã chuẩn hóa (trim + lowercase), nghĩa không trùng nhau. */
    val words: List<DemoWord> = listOf(
        DemoWord("resilient", "/rɪˈzɪliənt/", "adjective", "Able to recover quickly from difficult conditions.", "Children are often very resilient.", known = true, favorite = true),
        DemoWord("serendipity", "/ˌsɛrənˈdɪpəti/", "noun", "The occurrence of events by chance in a happy way.", "They met by pure serendipity."),
        DemoWord("ubiquitous", "/juːˈbɪkwɪtəs/", "adjective", "Present, appearing, or found everywhere.", "Smartphones are now ubiquitous.", favorite = true),
        DemoWord("ephemeral", "/ɪˈfɛmərəl/", "adjective", "Lasting for a very short time.", "Fame can be ephemeral."),
        DemoWord("vivid", "/ˈvɪvɪd/", "adjective", "Producing clear and strong images in the mind.", "She has vivid memories of that summer.", known = true, favorite = true),
        DemoWord("meticulous", "/məˈtɪkjələs/", "adjective", "Very careful about small details.", "He keeps meticulous records."),
        DemoWord("ambiguous", "/æmˈbɪɡjuəs/", "adjective", "Having more than one possible meaning.", "The question was ambiguous."),
        DemoWord("candid", "/ˈkændɪd/", "adjective", "Honest and direct in what one says.", "We had a candid conversation."),
        DemoWord("eloquent", "/ˈɛləkwənt/", "adjective", "Able to speak or write in a clear and moving way.", "She gave an eloquent speech.", known = true, favorite = true),
        DemoWord("diligent", "/ˈdɪlɪdʒənt/", "adjective", "Working hard with steady care and effort.", "Diligent students review every day.", known = true),
        DemoWord("curious", "/ˈkjʊəriəs/", "adjective", "Eager to know or learn something.", "The cat was curious about the box.", known = true),
        DemoWord("reluctant", "/rɪˈlʌktənt/", "adjective", "Not willing and therefore slow to act.", "He was reluctant to leave."),
        DemoWord("abundant", "/əˈbʌndənt/", "adjective", "Existing in very large quantities.", "Fish are abundant in this lake.", known = true),
        DemoWord("journey", "/ˈdʒɜːni/", "noun", "An act of travelling from one place to another.", "The journey took six hours.", known = true),
        DemoWord("harvest", "/ˈhɑːvɪst/", "noun", "The process of gathering ripe crops.", "The whole village helps with the harvest.", known = true),
        DemoWord("persuade", "/pəˈsweɪd/", "verb", "To make someone do something by giving good reasons.", "I persuaded her to join the team.", known = true),
        DemoWord("nostalgia", "/nɒˈstældʒə/", "noun", "A warm and slightly sad longing for the past.", "Old songs fill him with nostalgia.", favorite = true),
        DemoWord("inevitable", "/ɪnˈɛvɪtəbəl/", "adjective", "Certain to happen and impossible to avoid.", "Change is inevitable."),
        DemoWord("hesitate", "/ˈhɛzɪteɪt/", "verb", "To pause before speaking or acting because of doubt.", "Do not hesitate to ask.", known = true),
        DemoWord("genuine", "/ˈdʒɛnjuɪn/", "adjective", "Real and exactly what it appears to be.", "The bag is made of genuine leather.", known = true),
        DemoWord("scarce", "/skɛəs/", "adjective", "Not available in sufficient amounts.", "Water is scarce in the desert.", known = true),
        DemoWord("obstacle", "/ˈɒbstəkəl/", "noun", "Something that blocks the way or prevents progress.", "Lack of time is the main obstacle.", known = true),
        DemoWord("tranquil", "/ˈtræŋkwɪl/", "adjective", "Calm, quiet and peaceful.", "We stayed in a tranquil village.", favorite = true),
        DemoWord("versatile", "/ˈvɜːsətaɪl/", "adjective", "Having many different uses or skills.", "Eggs are a versatile ingredient."),
        DemoWord("accomplish", "/əˈkʌmplɪʃ/", "verb", "To succeed in finishing something.", "We accomplished a lot today.", known = true),
        DemoWord("brisk", "/brɪsk/", "adjective", "Quick, active and full of energy.", "They went for a brisk walk.", known = true),
        DemoWord("conceal", "/kənˈsiːl/", "verb", "To keep something hidden from view.", "He could not conceal his surprise."),
        DemoWord("fragile", "/ˈfrædʒaɪl/", "adjective", "Easily broken or damaged.", "Be careful, the vase is fragile.", known = true),
        DemoWord("glimpse", "/ɡlɪmps/", "noun", "A very brief look at something.", "I caught a glimpse of the sea.", known = true),
        DemoWord("humble", "/ˈhʌmbəl/", "adjective", "Not thinking of oneself as better than others.", "He stayed humble after winning.", known = true),
        DemoWord("keen", "/kiːn/", "adjective", "Very interested and enthusiastic.", "She is keen on photography.", known = true),
        DemoWord("linger", "/ˈlɪŋɡə/", "verb", "To stay somewhere longer than necessary.", "The smell of coffee lingered."),
        DemoWord("novel", "/ˈnɒvəl/", "noun", "A long written story about imaginary people and events.", "She is writing her first novel.", known = true),
        DemoWord("plausible", "/ˈplɔːzəbəl/", "adjective", "Seeming likely to be true.", "That is a plausible explanation."),
        DemoWord("rural", "/ˈrʊərəl/", "adjective", "Relating to the countryside.", "He grew up in a rural area.", known = true),
        DemoWord("swift", "/swɪft/", "adjective", "Happening or moving very fast.", "Thank you for your swift reply.", known = true),
        DemoWord("thrive", "/θraɪv/", "verb", "To grow and develop very well.", "These plants thrive in the shade.", known = true),
        DemoWord("vague", "/veɪɡ/", "adjective", "Not clearly expressed or understood.", "His answer was rather vague."),
        DemoWord("weary", "/ˈwɪəri/", "adjective", "Very tired after long effort.", "The weary travellers sat down.", known = true),
        DemoWord("yield", "/jiːld/", "verb", "To produce a result or a crop.", "The study yielded useful data.", known = true),
    )

    /** Tra gần nhất trước. */
    val recentSearches: List<String> =
        listOf("resilient", "serendipity", "vivid", "ubiquitous", "ephemeral", "meticulous", "eloquent", "nostalgia")

    val quizzes: List<DemoQuiz> = listOf(
        DemoQuiz(
            hoursAgo = 2,
            answers = listOf(
                DemoAnswer("eloquent"),
                DemoAnswer("ubiquitous", chosenWord = "ephemeral"),
                DemoAnswer("diligent"),
                DemoAnswer("curious"),
                DemoAnswer("ephemeral"),
                DemoAnswer("candid", chosenWord = "vague"),
                DemoAnswer("abundant"),
                DemoAnswer("genuine"),
                DemoAnswer("hesitate"),
                DemoAnswer("fragile"),
            ),
        ),
        DemoQuiz(
            hoursAgo = 24,
            answers = listOf(
                DemoAnswer("resilient"),
                DemoAnswer("ephemeral", chosenWord = "swift"),
                DemoAnswer("vivid"),
                DemoAnswer("meticulous", chosenWord = "reluctant"),
                DemoAnswer("journey"),
                DemoAnswer("ubiquitous", chosenWord = "scarce"),
                DemoAnswer("harvest"),
                DemoAnswer("ambiguous", chosenWord = "plausible"),
                DemoAnswer("persuade"),
                DemoAnswer("scarce"),
            ),
        ),
        DemoQuiz(
            hoursAgo = 72,
            answers = listOf(
                DemoAnswer("ubiquitous", chosenWord = "versatile"),
                DemoAnswer("resilient"),
                DemoAnswer("vivid"),
                DemoAnswer("ephemeral", chosenWord = "fragile"),
                DemoAnswer("eloquent"),
                DemoAnswer("diligent"),
                DemoAnswer("journey"),
                DemoAnswer("curious"),
                DemoAnswer("harvest"),
                DemoAnswer("abundant"),
            ),
        ),
    )
}
