package com.papercliff.app.data

import com.papercliff.app.domain.Edit
import com.papercliff.app.domain.MediaKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class EditRepository(private val db: PaperCliffDb) {
    private val dao get() = db.edits()

    suspend fun get(m: MediaKey): Edit = dao.get(m.value)?.toEdit() ?: Edit()

    suspend fun put(m: MediaKey, e: Edit) {
        dao.put(MediaEditEntity(m.value, e.filter, e.blurPx, e.dimPct, e.zoomPct, e.panX, e.panY))
    }

    fun observe(m: MediaKey): Flow<Edit> = dao.observe(m.value).map { it?.toEdit() ?: Edit() }

    private fun MediaEditEntity.toEdit() = Edit(filter, blurPx, dimPct, zoomPct, panX, panY)
}
