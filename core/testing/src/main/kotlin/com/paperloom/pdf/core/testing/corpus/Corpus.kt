/**
 * Shared constants of the golden PDF corpus (`core:testing`, P2.5). Kept outside [CorpusFile]
 * because enum entries can't read their own companion object during initialisation.
 */
package com.paperloom.pdf.core.testing.corpus

/** Corpus-wide test data. Never real credentials. */
object Corpus {
    /** User password of the encrypted corpus files. */
    const val PASSWORD = "paperloom"

    /** Owner password of the encrypted/restricted corpus files. */
    const val OWNER_PASSWORD = "paperloom-owner"

    /** Resource folder holding the corpus. */
    const val DIR = "corpus"
}
