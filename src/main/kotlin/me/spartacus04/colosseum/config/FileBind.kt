package me.spartacus04.colosseum.config

import com.google.gson.annotations.SerializedName
import me.spartacus04.colosseum.ColosseumPlugin

/**
 * The class `FileBind` is used to bind a file to a class.
 *
 * @param filePath The path of the file.
 * @param clazz The class to bind the file to.
 */
open class FileBind(@Transient private val filePath: String, @Transient private val clazz: Class<*>, @Transient private val plugin: ColosseumPlugin) {
    /**
     * Reads the file and binds it to the class.
     */
    open fun read() {
        if(!plugin.dataFolder.exists()) plugin.dataFolder.mkdirs()

        val file = plugin.dataFolder.resolve(filePath)

        if(!file.exists()) {
            file.createNewFile()

            save()
        }

        parseFromJson(file.readText())
    }

    /**
     * Reads the file from the specified text and binds it to the class.
     *
     * @param text The text to read from.
     *
     * @return Returns true if the text was successfully read, otherwise false.
     */
    fun parseFromJson(text: String) : Boolean {
        try {
            val obj = plugin.gson.fromJson(text, clazz)

            obj.javaClass.declaredFields.forEach { field ->
                field.isAccessible = true

                field.set(this, field.get(obj))
            }

            return true
        } catch (_: Exception) {
            return false
        }
    }

    /**
     * Saves the class to the file.
     */
    open fun save() {
        var text = plugin.gson.toJson(this)

        clazz.declaredFields.forEach { field ->
            field.isAccessible = true

            if(!field.isAnnotationPresent(ConfigField::class.java)) return@forEach

            val configField = field.getAnnotation(ConfigField::class.java)
            val serializedName = field.getAnnotation(SerializedName::class.java)?.value ?: configField.name

            val propertyPattern = Regex("(?m)^([ \\t]*)\"${Regex.escape(serializedName)}\"[ \\t]*:")
            val match = propertyPattern.find(text) ?: return@forEach
            val indentation = match.groupValues[1]
            text = text.replaceRange(
                match.range,
                "$indentation// ${configField.description} (Default value: ${configField.defaultValue})\n$indentation\"$serializedName\":"
            )
        }

        if(!plugin.dataFolder.exists()) plugin.dataFolder.mkdirs()

        plugin.dataFolder.resolve(filePath).writeText(text)
    }

    companion object {
        /**
         * Creates a new instance of the specified class and binds it to the file.
         *
         * @param clazz The class to bind the file to.
         *
         * @return The instance of the class.
         */
        fun <T : FileBind> create(clazz: Class<T>): T {
            val instance = clazz.getDeclaredConstructor().newInstance()

            instance.read()

            return instance
        }
    }
}