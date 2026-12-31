package me.spartacus04.colosseum.commandHandling.command

import me.spartacus04.colosseum.ColosseumPlugin
import me.spartacus04.colosseum.commandHandling.argument.arguments.ArgumentString
import me.spartacus04.colosseum.commandHandling.exceptions.MalformedArgumentException
import me.spartacus04.colosseum.i18n.trySendI18nError
import me.spartacus04.colosseum.logging.sendInfo
import org.bukkit.command.Command
import org.bukkit.command.CommandSender

/**
 * Represents a nested command that contains sub-commands.
 *
 * @property plugin The ColosseumPlugin instance.
 * @property name The name of the nested command.
 * @property subCommands The list of sub-commands under this nested command.
 */
abstract class ColosseumNestedCommand(val plugin: ColosseumPlugin, val name: String, val subCommands: List<ColosseumCommand>) : ColosseumCommand(plugin) {
    /**
     * Constructs the command descriptor for the nested command. This includes setting up
     * the arguments to handle sub-commands and any additional arguments.
     *
     * @param name The name of the command.
     * @param init A lambda to initialize additional properties of the CommandData.Builder.
     *
     * @return The constructed CommandData for the nested command.
     */
    final override fun commandDescriptor(name: String, init: CommandData.Builder.() -> Unit): CommandData {
        return CommandData.Builder(plugin, name).apply(init).apply {
            this.arguments = mutableListOf(
                ArgumentString(
                    subCommands.map {
                        it.commandData.subCommandName ?: it.commandData.name
                    },
                    false
                ),
                ArgumentString(
                    isGreedy = true
                )
            )

            this.optionalArguments = mutableListOf()
        }.build()
    }

    /**
     * Constructs the command descriptor for the nested command using the class's name. This includes setting up
     * the arguments to handle sub-commands and any additional arguments.
     *
     * @param init A lambda to initialize additional properties of the CommandData.Builder.
     * @return The constructed CommandData for the nested command.
     */
    fun commandDescriptor(init: CommandData.Builder.() -> Unit): CommandData {
        return commandDescriptor(name, init)
    }

    /**
     * Handles the execution of the nested command by delegating to the appropriate sub-command.
     *
     * @param sender The command sender.
     * @param command The command being executed.
     * @param label The command label.
     * @param args The command arguments.
     */
    final override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if(!checkPermissions(sender)) return true

        if(args.isEmpty()) {
            return handleParsedCommand(sender, label, emptyArray())
        }

        val subCommandName = args[0]

        val subCommand = subCommands.find {
            it.commandData.subCommandName == subCommandName || it.commandData.name == subCommandName
        } ?: run {
            sender.trySendI18nError(plugin, "error-malformed-argument", MalformedArgumentException(subCommandName, "valid sub command").message!!,
                "expected" to "valid sub command",
                "at" to subCommandName
            )
            return true
        }

        val subLabel = subCommand.commandData.subCommandName ?: subCommand.commandData.name

        subCommand.onCommand(sender, command, "$label $subLabel", args.drop(1).toTypedArray())

        return true
    }

    /**
     * Handles tab completion for the nested command by delegating to the appropriate sub-command.
     *
     * @param sender The command sender.
     * @param command The command being executed.
     * @param label The command label.
     * @param args The command arguments.
     *
     * @return A list of possible completions for the command.
     */
    final override fun onTabComplete(sender: CommandSender, command: Command, label: String, args: Array<out String>): List<String>? {
        if(args.size == 1) {
            val input = args[0]
            return subCommands.map {
                it.commandData.subCommandName ?: it.commandData.name
            }.filter { it.startsWith(input) }
        }

        val subCommandName = args.getOrNull(0) ?: return emptyList()

        val subCommand = subCommands.find {
            it.commandData.subCommandName == subCommandName || it.commandData.name == subCommandName
        } ?: return emptyList()

        val subLabel = subCommand.commandData.subCommandName ?: subCommand.commandData.name

        val subArgs = args.copyOfRange(1, args.size)
        return subCommand.onTabComplete(sender, command, "$label $subLabel", subArgs)
    }
    
    override fun execute(ctx: CommandContext<CommandSender>) {
        ctx.sender.sendInfo(plugin, "Available commands:")

        subCommands.forEach { subCommand ->
            val subCommandName = subCommand.commandData.subCommandName ?: subCommand.commandData.name
            val description = subCommand.commandData.description
            val message = if(description.isNotBlank()) "- $subCommandName - $description" else "- $subCommandName"

            ctx.sender.sendInfo(plugin, message)
        }
    }
}