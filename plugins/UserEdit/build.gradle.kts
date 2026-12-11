version = "0.1.0"
description = "Customize how users appear in your client - local only."

aliucord {
    val thisRef = this
    var currentClass: Class<*>? = thisRef.javaClass
    var currentField: java.lang.reflect.Field? = null
    while (currentClass != null && currentField == null) {
        currentField = try {
            currentClass.getDeclaredField("authors")
        } catch (e: NoSuchFieldException) {
            null
        }
        if (currentField == null) currentClass = currentClass.superclass
    }
    currentField!!.isAccessible = true
    @Suppress("UNCHECKED_CAST")
    val authorsList = currentField.get(thisRef) as org.gradle.api.provider.ListProperty<Any>

    author("eggs", 0L, hyperlink = false)

    val entries = authorsList.get().toMutableList()
    authorsList.set(listOf(entries.last()))
    println("AUTHOR_RESULT -> " + authorsList.get())
    changelog.set(
        """
        # 0.1.0
        * Initial scaffold
        """.trimIndent(),
    )
    deploy.set(true)
}
