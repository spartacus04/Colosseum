package me.spartacus04.colosseum.commandHandling.command

import me.spartacus04.colosseum.ColosseumPlugin
import me.spartacus04.colosseum.logging.sendConfirm
import org.bukkit.command.CommandSender

/**
 * Base command class for Colosseum commands. This class serves as the root command that can contain multiple sub-commands.
 *
 * @param plugin The Colosseum plugin instance.
 * @param name The name of the base command.
 * @param subCommands A list of sub-commands under this base command.
 */
open class ColosseumBaseCommand(plugin: ColosseumPlugin, name: String, subCommands: List<ColosseumCommand>) : ColosseumNestedCommand(plugin, name, subCommands) {
    override val commandData = commandDescriptor(name) { }
    
    @Suppress("DEPRECATION")
    override fun execute(ctx: CommandContext<CommandSender>) {
        ctx.sender.sendConfirm(plugin, "Version: ${plugin.description.version}")
        super.execute(ctx)
    }
}