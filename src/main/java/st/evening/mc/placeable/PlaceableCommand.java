package st.evening.mc.placeable;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.List;

public class PlaceableCommand extends CommandBase {
    private static final String LANG_USAGE = "commands.placeable.usage";
    private static final String LANG_SUCCESS = "commands.placeable.success";
    private static final String LANG_ERROR = "commands.placeable.error";

    private static final String SUB_RELOAD = "reload";

    @Override
    public String getName() {
        return "placeable";
    }

    @Override
    public String getUsage(final ICommandSender sender) {
        return LANG_USAGE;
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 3;
    }

    @Override
    public void execute(final MinecraftServer server, final ICommandSender sender, final String[] args)
            throws CommandException {
        if (args.length != 1 || !args[0].equals(SUB_RELOAD)) throw new WrongUsageException(LANG_USAGE);
        final boolean success = Placeable.INSTANCE.reloadConfig();
        Placeable.INSTANCE.broadcastConfigSync();
        notifyCommandListener(sender, this, success ? LANG_SUCCESS : LANG_ERROR);
    }

    @Override
    public List<String> getTabCompletions(final MinecraftServer server, final ICommandSender sender,
                                          final String[] args, @Nullable final BlockPos targetPos) {
        return args.length == 1 ? Collections.singletonList(SUB_RELOAD) : Collections.emptyList();
    }
}
