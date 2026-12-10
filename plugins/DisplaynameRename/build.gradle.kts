version = "1.0.0"
description = "Rename users locally - only visible to you."

aliucord {
    val _this = this
    var _cls: Class<*>? = _this.javaClass
    var _field: java.lang.reflect.Field? = null
    while (_cls != null && _field == null) {
        _field = try { _cls.getDeclaredField("authors") } catch (e: NoSuchFieldException) { null }
        if (_field == null) _cls = _cls.superclass
    }
    _field!!.isAccessible = true
    @Suppress("UNCHECKED_CAST")
    val _authors = _field.get(_this) as org.gradle.api.provider.ListProperty<Any>

    author("eggs", 0L, hyperlink = false)

    val _entries = _authors.get().toMutableList()
    _authors.set(listOf(_entries.last()))
    println("AUTHOR_RESULT -> " + _authors.get())
    changelog.set(
        """
        # 1.0.0
        * Initial release
        """.trimIndent(),
    )
    deploy.set(true)
}
