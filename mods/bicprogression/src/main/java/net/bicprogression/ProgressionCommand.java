package net.bicprogression;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /bicprogression: the world day, the tier and when the next tier opens. */
public final class ProgressionCommand {
    private ProgressionCommand() {}

    static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("bicprogression").executes(ctx -> {
            var server = ctx.getSource().getServer();
            long day = Tiers.day(server);
            int tier = Tiers.worldTier(day);
            String next = tier < 5 ? ", tier " + (tier + 1) + " opens on day " + Tiers.dayOfTier(tier + 1) : ", the last tier";
            ctx.getSource().sendSuccess(() -> Component.literal("Born in Chaos: day " + day + ", tier " + tier + next), false);
            return tier;
        }));
    }
}
