package me.spartacus04.colosseum.utils.version.annotations

/**
 * Annotation to mark classes that are only compatible with Spigot Minecraft server versions.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@MustBeDocumented
annotation class OnlySpigot