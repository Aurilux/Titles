package aurilux.titles.client.gui.button;

import aurilux.titles.common.TitlesMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ToggleImageButton extends ImageButton {
    private boolean toggle;

    public ToggleImageButton(int x, int y, int width, int height, WidgetSprites sprites, Button.OnPress onPress, boolean startValue) {
        super(x, y, width, height, sprites, onPress);
        toggle = startValue;
    }

    public void toggle() {
         toggle = !toggle;
    }

    public boolean getValue() {
        return toggle;
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        ResourceLocation resourceLocation = this.sprites.get(this.getValue(), this.isHovered());
        graphics.blitSprite(resourceLocation, this.getX(), this.getY(), this.width, this.height);
    }
}