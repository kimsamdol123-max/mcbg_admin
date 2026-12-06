package com.mcbgadmin;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;
import java.util.List;

@Mod.EventBusSubscriber(modid = McbgAdminMod.MODID)
public class AdminCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(build("관리자"));
        d.register(build("mcbgadmin")); // 한글 명령어가 안 될 때를 대비한 영문 대체 명령어
    }

    private static boolean isOp(CommandSourceStack src) {
        return src.hasPermission(2);
    }

    private static boolean isManager(CommandSourceStack src) {
        ServerPlayer player = src.getPlayer();
        return player != null && AdminData.get(src.getServer()).contains(player.getUUID());
    }

    private static LiteralArgumentBuilder<CommandSourceStack> build(String root) {
        return Commands.literal(root)
                .then(Commands.literal("추가")
                        .requires(AdminCommands::isOp)
                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .executes(AdminCommands::add)))
                .then(Commands.literal("제거")
                        .requires(AdminCommands::isOp)
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        AdminData.get(ctx.getSource().getServer()).names(), builder))
                                .executes(AdminCommands::remove)))
                .then(Commands.literal("목록")
                        .requires(AdminCommands::isOp)
                        .executes(AdminCommands::list))
                .then(Commands.literal("시작")
                        .requires(src -> isOp(src) || isManager(src))
                        .executes(ctx -> runMatchCommand(ctx, "mcbg map start", "경기 시작")))
                .then(Commands.literal("종료")
                        .requires(src -> isOp(src) || isManager(src))
                        .executes(ctx -> runMatchCommand(ctx, "mcbg map stop", "경기 종료")));
    }

    private static int add(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack src = ctx.getSource();
        Collection<GameProfile> profiles = GameProfileArgument.getGameProfiles(ctx, "player");
        AdminData data = AdminData.get(src.getServer());
        int count = 0;
        for (GameProfile p : profiles) {
            boolean isNew = data.add(p.getId(), p.getName());
            String msg = isNew ? "경기 관리자로 등록했습니다: " : "이미 등록된 관리자입니다: ";
            src.sendSuccess(() -> Component.literal("[MCBG] " + msg + p.getName()), true);
            count++;
        }
        return count;
    }

    private static int remove(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack src = ctx.getSource();
        String name = StringArgumentType.getString(ctx, "name");
        AdminData data = AdminData.get(src.getServer());
        if (data.removeByName(name)) {
            src.sendSuccess(() -> Component.literal("[MCBG] 경기 관리자에서 해제했습니다: " + name), true);
            return 1;
        }
        src.sendFailure(Component.literal("[MCBG] 등록된 관리자가 아닙니다: " + name));
        return 0;
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack src = ctx.getSource();
        List<String> names = AdminData.get(src.getServer()).names();
        if (names.isEmpty()) {
            src.sendSuccess(() -> Component.literal("[MCBG] 등록된 경기 관리자가 없습니다."), false);
        } else {
            src.sendSuccess(() -> Component.literal(
                    "[MCBG] 경기 관리자 (" + names.size() + "명): " + String.join(", ", names)), false);
        }
        return names.size();
    }

    /** 기존 MCBG 명령어를 권한 레벨 2로 대신 실행한다. 관리자에게 OP를 부여하지 않는다. */
    private static int runMatchCommand(CommandContext<CommandSourceStack> ctx, String command, String label) {
        CommandSourceStack src = ctx.getSource();
        CommandSourceStack elevated = src.hasPermission(2) ? src : src.withPermission(2);
        McbgAdminMod.LOGGER.info("[MCBG Admin] {} requested {}", src.getTextName(), label);
        src.getServer().getCommands().performPrefixedCommand(elevated, command);
        return 1;
    }
}
