package com.uit.vocabbuilder.domain.repository

import com.uit.vocabbuilder.domain.model.SaveResult
import com.uit.vocabbuilder.domain.model.Word
import com.uit.vocabbuilder.domain.model.WordCounts
import com.uit.vocabbuilder.domain.model.WordDetail
import com.uit.vocabbuilder.domain.model.WordFilter
import kotlinx.coroutines.flow.Flow

interface SavedWordRepository {
    val savedWords: Flow<List<Word>>
    fun isSaved(text: String): Flow<Boolean>

    /** Từ đã lưu dưới dạng chi tiết (một nghĩa), dùng khi offline; null nếu chưa lưu hoặc lỗi DB. */
    suspend fun findSaved(text: String): WordDetail?

    /** Lưu định nghĩa đầu tiên của nghĩa đầu tiên có định nghĩa; không có thì trả Failed. */
    suspend fun save(detail: WordDetail): SaveResult

    /** true nếu đã xóa. Xóa từ thì mất luôn đánh dấu yêu thích. */
    suspend fun delete(text: String): Boolean

    val favoriteWords: Flow<List<Word>>

    /** false nếu từ chưa được lưu. */
    suspend fun setFavorite(text: String, favorite: Boolean): Boolean

    // ---- S3 (#11): tìm kiếm, lọc, sửa ----

    /**
     * Từ đã lưu có chứa [query] (không phân biệt hoa thường; rỗng là tất cả) và khớp [filter].
     * [deckId] khác null thì chỉ lấy từ trong bộ đó (S6 #53).
     * Từ bắt đầu bằng [query] đứng trước, sau đó mới nhất trước.
     */
    fun search(query: String = "", filter: WordFilter = WordFilter.ALL, deckId: Long? = null): Flow<List<Word>>

    /** Số từ theo từng bộ lọc; tự cập nhật khi lưu/xóa/đổi trạng thái. */
    val counts: Flow<WordCounts>

    /** Như [counts] nhưng chỉ tính từ trong một bộ (S6 #53). */
    fun countsInDeck(deckId: Long): Flow<WordCounts>

    /**
     * Sửa nghĩa và ví dụ của một từ đã lưu; khóa [text] không đổi nên không thể tạo trùng.
     * false nếu từ chưa được lưu hoặc [definition] trống. Ví dụ trống được lưu là null.
     */
    suspend fun update(text: String, definition: String, example: String?): Boolean

    /** Đánh dấu "đã biết" / "chưa nhớ"; false nếu từ chưa được lưu. */
    suspend fun setKnown(text: String, known: Boolean): Boolean

    // ---- S3 (#12): yêu thích ở màn Chi tiết, truy vấn cho Flashcard/Quiz ----

    fun isFavorite(text: String): Flow<Boolean>

    /**
     * Ảnh chụp tối đa [limit] từ khớp [filter], thứ tự ngẫu nhiên, để bắt đầu một lượt Flashcard/Quiz.
     * Là hàm suspend (không phải Flow) để lượt học không bị xáo lại khi DB đổi giữa chừng.
     */
    suspend fun studyWords(filter: WordFilter = WordFilter.ALL, limit: Int = 20, deckId: Long? = null): List<Word>

    /**
     * Tối đa [limit] từ đã đến hạn ôn tập, hạn cũ nhất trước (từ mới lưu đến hạn ngay).
     * Là ảnh chụp một lần như [studyWords].
     */
    suspend fun dueWords(limit: Int = 20, deckId: Long? = null): List<Word>

    /** Số từ đang đến hạn ôn, tính theo thời điểm gọi hàm; tự cập nhật khi sổ từ đổi. */
    fun dueCount(): Flow<Int>

    /**
     * Ghi kết quả một lần ôn: đặt "đã biết" = [remembered], chuyển hộp ôn tập và hạn ôn kế tiếp
     * theo [com.uit.vocabbuilder.domain.model.ReviewSchedule]. false nếu từ chưa được lưu hoặc lỗi DB.
     */
    suspend fun review(text: String, remembered: Boolean): Boolean

    /**
     * Tối đa [count] định nghĩa ngẫu nhiên của các từ **khác** [text], không trùng nhau và không trùng
     * định nghĩa của [text]: dùng làm đáp án sai cho câu trắc nghiệm. Có thể ít hơn [count] nếu sổ từ ít.
     */
    suspend fun distractors(text: String, count: Int = 3): List<String>
}
