package de.thedead2.mc_libs.commands;

import com.google.common.base.Preconditions;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.function.Predicate;

public class CommandBuilder {
    private static final Logger LOGGER = LoggerFactory.getLogger("CommandManager");

    private static final List<LiteralArgumentBuilder<CommandSourceStack>> COMMANDS = new ArrayList<>();

    private final String commandPath;
    private final Map<String, ArgumentType<?>> arguments = new HashMap<>();
    private final Map<String, SuggestionProvider<CommandSourceStack>> suggestions = new HashMap<>();
    private Command<CommandSourceStack> command;
    private Predicate<CommandSourceStack> requirement;


    private CommandBuilder(String commandPath) {
        this.commandPath = commandPath;
    }

    public static CommandBuilder newCommand(String commandPath) {
        return new CommandBuilder(commandPath);
    }

    public CommandBuilder withArgument(String name, ArgumentType<?> argument) {
        Preconditions.checkNotNull(name);
        Preconditions.checkNotNull(argument);

        this.arguments.put(name, argument);
        return this;
    }

    public CommandBuilder withSuggestion(String name, SuggestionProvider<CommandSourceStack> suggestion) {
        Preconditions.checkNotNull(name);
        Preconditions.checkNotNull(suggestion);

        this.suggestions.put(name, suggestion);
        return this;
    }

    public CommandBuilder withRequirement(Predicate<CommandSourceStack> requirement) {
        this.requirement = requirement;
        return this;
    }

    public CommandBuilder withAction(CommandWrapper action) {
        this.command = (context) -> {
            try {
                return action.runCommand(context).ordinal();
            } catch (Throwable throwable) {
                LOGGER.error("Error executing the command!", throwable);
                context.getSource().sendFailure(Component.literal("Error executing the command: " + throwable.getMessage()));
                return CommandResult.FAILURE.ordinal();
            }
        };
        return this;
    }

    public void buildAndRegister() {
        COMMANDS.add(this.build());
    }

    public LiteralArgumentBuilder<CommandSourceStack> build() {
        Preconditions.checkNotNull(this.commandPath, "Command path cannot be null!");
        Preconditions.checkNotNull(this.command, "Command action cannot be null!");

        List<String> commandParts = resolveCommandParts();
        if (commandParts.isEmpty()) {
            throw new IllegalArgumentException("Command path cannot be empty!");
        }

        LiteralArgumentBuilder<CommandSourceStack> rootNode = Commands.literal("ca");

        if (this.requirement != null) {
            rootNode = rootNode.requires(this.requirement);
        }

        ArgumentBuilder<CommandSourceStack, ?> commandTree = createCommandFromParts(commandParts);

        return rootNode.then(commandTree);
    }

    private ArgumentBuilder<CommandSourceStack, ?> createCommandFromParts(List<String> commandParts) {
        String currentPart = commandParts.getFirst();
        ArgumentBuilder<CommandSourceStack, ?> currentNode;

        if (currentPart.startsWith("[") && currentPart.endsWith("]")) {
            if (arguments.isEmpty() || !arguments.containsKey(currentPart)) {
                throw new NullPointerException("Can't create command argument because argument type missing for: " + currentPart);
            }
            currentNode = addArgument(currentPart.substring(1, currentPart.length() - 1), arguments.get(currentPart), suggestions.get(currentPart));
        } else {
            currentNode = Commands.literal(currentPart);
        }

        if (commandParts.size() == 1) {
            return currentNode.executes(command);
        }

        ArgumentBuilder<CommandSourceStack, ?> childNode = createCommandFromParts(commandParts.subList(1, commandParts.size()));
        return currentNode.then(childNode);
    }

    private List<String> resolveCommandParts() {
        return Arrays.stream(this.commandPath.split("/"))
                .filter(s -> !s.isEmpty())
                .toList();
    }

    private ArgumentBuilder<CommandSourceStack, ?> addArgument(String name, ArgumentType<?> argumentType, SuggestionProvider<CommandSourceStack> suggestionProvider) {
        if (name == null || argumentType == null) {
            throw new NullPointerException("Can't create command argument because argument or suggestion is null!");
        }
        if (suggestionProvider == null) {
            return Commands.argument(name, argumentType);
        } else {
            return Commands.argument(name, argumentType).suggests(suggestionProvider);
        }
    }

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        COMMANDS.forEach(dispatcher::register);
    }
}
