package gruvi.infra.db

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import gruvi.jvm.backup.Backup

object Week {
    fun run(
        ctx: Context,
        b: Backup,
    ) {
        if (!b.due()) return
        val tree = Uri.parse(b.folder() ?: return)
        val r = ctx.contentResolver
        val root = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        b.weekly(
            { name ->
                val u = DocumentsContract.createDocument(r, root, MIME, name) ?: error("create")
                r.openOutputStream(u) ?: error("open")
            },
            { list(r, tree).map { it.first } },
            { name -> list(r, tree).firstOrNull { it.first == name }?.let { DocumentsContract.deleteDocument(r, it.second) } },
        )
    }

    private fun list(
        r: ContentResolver,
        tree: Uri,
    ): List<Pair<String, Uri>> {
        val kids = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val cols = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        return r.query(kids, cols, null, null, null)?.use { c ->
            buildList {
                while (c.moveToNext()) add(c.getString(0) to DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(1)))
            }
        }.orEmpty()
    }

    const val MIME = "application/octet-stream"
}
