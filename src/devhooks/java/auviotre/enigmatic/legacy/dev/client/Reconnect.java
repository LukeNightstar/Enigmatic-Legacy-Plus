package auviotre.enigmatic.legacy.dev.client;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

/**
 * Joins a server again when tools/dev.sh leaves the address in a file. The driver's actions arrive from the server,
 * so nothing else reaches a client that was kicked or whose server restarted.
 */
final class Reconnect {
    private static final String REQUEST_FILE = "eldev-reconnect";

    private Reconnect() {}

    static void tick(Minecraft minecraft) {
        if (minecraft.level != null || minecraft.screen instanceof ConnectScreen) return;
        Path request = minecraft.gameDirectory.toPath().resolve(REQUEST_FILE);
        if (!Files.exists(request)) return;
        String address;
        try {
            address = Files.readString(request).strip();
            Files.delete(request);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        ConnectScreen.startConnecting(new TitleScreen(), minecraft, ServerAddress.parseString(address), new ServerData("dev", address, ServerData.Type.OTHER), false, null);
    }
}
