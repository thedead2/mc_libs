package de.thedead2.mc_libs.commands;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;

@FunctionalInterface
public interface CommandWrapper {

    CommandResult runCommand(CommandContext<CommandSourceStack> context) throws CommandSyntaxException;
}
