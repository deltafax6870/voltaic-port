package voltaic.prefab.screen;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;

/** Current keyboard state for callbacks that do not carry a native key event. */
public final class NativeScreenInput {
    private NativeScreenInput() {}
    public static int modifiers() {
        var client = Minecraft.getInstance();
        int flags = (client.hasShiftDown() ? 1 : 0) | (client.hasControlDown() ? 2 : 0) | (client.hasAltDown() ? 4 : 0);
        if (InputConstants.isKeyDown(client.getWindow(),343) || InputConstants.isKeyDown(client.getWindow(),347)) flags |= 8;
        return flags;
    }
    public static boolean hasControlDown() { return new KeyEvent(0,0,modifiers()).hasControlDownWithQuirk(); }
    public static boolean hasShiftDown() { return Minecraft.getInstance().hasShiftDown(); }
}
