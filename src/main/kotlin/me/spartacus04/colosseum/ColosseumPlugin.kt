package me.spartacus04.colosseum

import com.google.gson.FieldNamingStrategy
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.Strictness
import me.spartacus04.colosseum.commandHandling.ColosseumCommandRegistrant
import me.spartacus04.colosseum.config.ConfigField
import me.spartacus04.colosseum.i18n.ColosseumI18nManager
import me.spartacus04.colosseum.i18n.ColosseumI18nManagerBuilder
import me.spartacus04.colosseum.listeners.InterfaceColosseumListener
import me.spartacus04.colosseum.logging.MessageFormatter
import me.spartacus04.colosseum.logging.PluginLogger
import me.spartacus04.colosseum.scheduler.ColosseumScheduler
import me.spartacus04.colosseum.utils.main.PluginMain
import me.spartacus04.colosseum.utils.version.MinecraftServerVersion
import org.bukkit.plugin.java.JavaPlugin
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.lang.reflect.Field
import java.net.URI
import java.util.logging.Logger

@Suppress("DEPRECATION")
abstract class ColosseumPlugin : JavaPlugin() {
    private val prefix = this.description.prefix ?: this.name
    val isDebug by lazy { debugCheck() }
    private val listeners: MutableList<InterfaceColosseumListener> = mutableListOf()

    /**
     * The scheduler for the plugin. Used to run tasks asynchronously or synchronously.
     */
    val scheduler = ColosseumScheduler.getScheduler(this)

    /**
     * The logger for the plugin. Used to log messages to the console.
     */
    val colosseumLogger = PluginLogger(isDebug, prefix)

    /**
     * The message formatter for the plugin. Used to format messages with the plugin prefix.
     */
    val messageFormatter = MessageFormatter(prefix)

    /**
     * The Minecraft server version the plugin is running on.
     */
    val serverVersion = MinecraftServerVersion(this)

    /**
     * The command registrant for the plugin. Used to register commands.
     */
    val commandRegistrant = ColosseumCommandRegistrant(this)

    /**
     * The i18n manager for the plugin. Used to manage internationalization and localization.
     */
    val i18nManager: ColosseumI18nManager by lazy {
        i18n?.build() ?: throw IllegalStateException("No i18n manager configured")
    }

    /**
     * The i18n manager builder for the plugin. Used to configure the i18n manager.
     * Override this property to provide a custom i18n manager builder.
     * If not provided, no i18n manager will be available and calling `i18nManager` will throw an exception.
     */
    open val i18n: ColosseumI18nManagerBuilder? = null

    /**
     * Checks if the plugin is running in debug mode. This is determined by the plugin version containing "dev".
     * Override this property to change the debug check behaviour.
     */
    open val debugCheck: () -> Boolean = { this.description.version.contains("dev") }

    /**
     * The logger for the plugin.
     */
    @Deprecated("Use `colosseumLogger` instead", ReplaceWith("colosseumLogger"))
    override fun getLogger(): Logger = super.logger

    /**
     * Checks for updates for the plugin on GitHub.
     *
     * @param repo The GitHub repository in the format "owner/repo".
     * @param consumer A function that consumes the latest version string.
     */
    fun checkForUpdates(repo: String, consumer: (String) -> Unit) {
        this.scheduler.runTaskAsynchronously {
            try {
                val reader = BufferedReader(
                    InputStreamReader(
                        URI("https://api.github.com/repos/$repo/releases/latest").toURL().openStream()
                    )
                )
                val text = reader.use {
                    it.readText()
                }

                val version = Regex("\"tag_name\": ?\"([^\"]+)\"").find(text)?.groupValues?.get(1)!!
                this.colosseumLogger.debug("Latest version: $version")
                consumer(version)
            } catch (exception: IOException) {
                this.colosseumLogger.warn("Unable to check for updates: " + exception.message)
            }
        }
    }

    /**
     * Builds the i18n manager for the plugin.
     *
     * @param builderAction The action to configure the i18n manager builder.
     * @return The i18n manager.
     */
    fun i18nBuilder(builderAction: ColosseumI18nManagerBuilder.() -> Unit) =
        ColosseumI18nManagerBuilder(this).apply(builderAction)


    /**
     * Registers commands for the plugin. This should be called during plugin initialization.
     *
     * @param commandsAction The action to configure the command registrant.
     */
    fun registerCommands(commandsAction: ColosseumCommandRegistrant.() -> Unit) {
        commandsAction(commandRegistrant)
        commandRegistrant.register()
    }

    /**
     * Registers Bukkit and packet listeners for the plugin. This should be called during plugin initialization.
     *
     * @param listeners The listener classes to register.
     */
    fun registerListeners(vararg listeners: Class<out InterfaceColosseumListener>) {
        val registered = listeners.fold(0) {acc, listener ->
            return@fold try {
                val listenerInst = listener.constructors.first { it.parameters.size == 1 }.newInstance(this) as InterfaceColosseumListener
                listenerInst.register()
                colosseumLogger.debug("Registered listener ${listener.simpleName}")
                this.listeners.add(listenerInst)
                acc + 1
            } catch (e: Exception) {
                colosseumLogger.error("Failed to register listener ${listener.simpleName}: ${e.message}")
                acc
            }
        }
        
        colosseumLogger.debug("Registered $registered/${listeners.size} listeners.")
    }
    
    /**
     * Unregisters Bukkit and packet listeners for the plugin.
     * 
     * @param listeners The listener classes to unregister.
     */
    fun unregisterListeners(vararg listeners: Class<out InterfaceColosseumListener>) {
        val unregistered = listeners.fold(0) {acc, listener ->
            return@fold try {
                val listenerInst = this.listeners.find { it::class.java == listener }
                if(listenerInst != null) {
                    listenerInst.unregister()
                    colosseumLogger.debug("Unregistered listener ${listener.simpleName}")
                    this.listeners.remove(listenerInst)
                    acc + 1
                } else {
                    colosseumLogger.warn("Listener ${listener.simpleName} not found.")
                    acc
                }
            } catch (e: Exception) {
                colosseumLogger.error("Failed to unregister listener ${listener.simpleName}: ${e.message}")
                acc
            }
        }
        
        colosseumLogger.debug("Unregistered $unregistered/${listeners.size} listeners.")
    }

    /**
     * The singleton GSON instance for the plugin. Lazily built. Uses [gsonBuilder]
     */
    val gson : Gson by lazy { 
        GsonBuilder()
            .setStrictness(Strictness.LENIENT)
            .setPrettyPrinting()
            .setFieldNamingStrategy { field ->
                val configField = field.getAnnotation(ConfigField::class.java)

                configField?.name ?: field.name
            }
            .apply(gsonBuilder)
            .create()
    }
    
    /**
     * Custom settings for building GSON
     */
    open val gsonBuilder : GsonBuilder.() -> Unit = {} 
    
    private val mainClass = PluginMain::class.java
}