package aurilux.titles.common.network;

import aurilux.titles.common.TitlesMod;
import aurilux.titles.common.network.messages.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.*;
import net.minecraftforge.server.ServerLifecycleHooks;

public class TitlesNetwork {
    private final static int protocol = 1;
    private static SimpleChannel CHANNEL;
    private static int index = 0;

    public static void init() {
        CHANNEL = ChannelBuilder
                .named(TitlesMod.prefix("main"))
                .networkProtocolVersion(protocol)
                .acceptedVersions(Channel.VersionTest.exact(protocol))
                .simpleChannel();

        // To client
        CHANNEL.messageBuilder(PacketSyncUnlockedTitle.class, index++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PacketSyncUnlockedTitle::encode)
                .decoder(PacketSyncUnlockedTitle::decode)
                .consumer(PacketSyncUnlockedTitle::handle)
                .add()
                .messageBuilder(PacketSyncAllDisplayTitles.class, index++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PacketSyncAllDisplayTitles::encode)
                .decoder(PacketSyncAllDisplayTitles::decode)
                .consumer(PacketSyncAllDisplayTitles::handle)
                .add()
                .messageBuilder(PacketSyncTitlesCapability.class, index++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PacketSyncTitlesCapability::encode)
                .decoder(PacketSyncTitlesCapability::decode)
                .consumer(PacketSyncTitlesCapability::handle)
                .add()
                .messageBuilder(PacketSyncDatapack.class, index++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PacketSyncDatapack::encode)
                .decoder(PacketSyncDatapack::decode)
                .consumer(PacketSyncDatapack::handle)
                .add()
                .messageBuilder(PacketSyncNickname.class, index++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PacketSyncNickname::encode)
                .decoder(PacketSyncNickname::decode)
                .consumer(PacketSyncNickname::handle)
                .add();

        // To server

        // To both
        CHANNEL.messageBuilder(PacketSyncDisplayTitle.class, index++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PacketSyncDisplayTitle::encode)
                .decoder(PacketSyncDisplayTitle::decode)
                .consumer(PacketSyncDisplayTitle::handle)
                .add()
                .messageBuilder(PacketSyncDisplayTitle.class, index++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PacketSyncDisplayTitle::encode)
                .decoder(PacketSyncDisplayTitle::decode)
                .consumer(PacketSyncDisplayTitle::handle)
                .add()
                .messageBuilder(PacketSyncGenderSetting.class, index++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PacketSyncGenderSetting::encode)
                .decoder(PacketSyncGenderSetting::decode)
                .consumer(PacketSyncGenderSetting::handle)
                .add()
                .messageBuilder(PacketSyncGenderSetting.class, index++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PacketSyncGenderSetting::encode)
                .decoder(PacketSyncGenderSetting::decode)
                .consumer(PacketSyncGenderSetting::handle)
                .add();

        CHANNEL.build();
    }

    public static void toServer(Object msg) {
        CHANNEL.send(msg, PacketDistributor.SERVER.noArg());
    }

    public static void toPlayer(Object msg, ServerPlayer player) {
        CHANNEL.send(msg, PacketDistributor.PLAYER.with(player));
    }

    public static void toAll(Object msg) {
        toAllExcept(msg, null);
    }

    public static void toAllExcept(Object msg, ServerPlayer ignoredPlayer) {
        for (var player : ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayers()) {
            if (ignoredPlayer == null || player != ignoredPlayer) {
                toPlayer(msg, player);
            }
            else {
                TitlesMod.LOG.info("Ignored specified player: {}", ignoredPlayer.getDisplayName().getString());
            }
        }
    }
}