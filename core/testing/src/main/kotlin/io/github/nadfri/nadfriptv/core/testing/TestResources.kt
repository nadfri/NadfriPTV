package io.github.nadfri.nadfriptv.core.testing

/** Reads a file of `core/testing/src/main/resources/testdata` (anonymised, `example.test` hosts only). */
object TestResources {
    fun text(path: String): String {
        val stream =
            checkNotNull(javaClass.classLoader?.getResourceAsStream("testdata/$path")) { "Missing test data $path" }
        return stream.use { it.readBytes().decodeToString() }
    }
}
