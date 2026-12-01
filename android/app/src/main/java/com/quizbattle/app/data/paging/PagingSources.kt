package com.quizbattle.app.data.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.quizbattle.app.data.remote.ApiService
import com.quizbattle.app.data.remote.LeaderboardEntryDto
import com.quizbattle.app.data.remote.PageDto
import com.quizbattle.app.data.remote.QuizDto
import kotlinx.coroutines.CancellationException

const val PAGE_SIZE = 20

data class QuizFilters(
    val search: String = "",
    val category: String? = null,
    val difficulty: String? = null,
    val sortBy: String = "newest",
)

abstract class PageSource<T : Any> : PagingSource<Int, T>() {
    abstract suspend fun fetch(page: Int): PageDto<T>

    override fun getRefreshKey(state: PagingState<Int, T>): Int? = null // будь-яке оновлення → з 1-ї сторінки

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, T> = try {
        val page = params.key ?: 1
        val result = fetch(page)
        LoadResult.Page(data = result.items, prevKey = null, nextKey = if (result.hasNext) page + 1 else null)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        LoadResult.Error(e)
    }
}

class QuizPagingSource(private val api: ApiService, private val filters: QuizFilters) : PageSource<QuizDto>() {
    override suspend fun fetch(page: Int) = api.quizzes(
        page = page,
        limit = PAGE_SIZE,
        search = filters.search.ifBlank { null },
        category = filters.category,
        difficulty = filters.difficulty,
        sortBy = filters.sortBy,
    )
}

class LeaderboardPagingSource(private val api: ApiService) : PageSource<LeaderboardEntryDto>() {
    override suspend fun fetch(page: Int) = api.leaderboard(page, PAGE_SIZE)
}
