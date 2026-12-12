package voltaic.api.screen;

import net.minecraft.client.gui.Font;
import net.neoforged.api.distmarker.Dist;

public interface IScreenWrapper {

    double getGuiWidth();

    double getGuiHeight();

    Font getFontRenderer();

}