package io.github.mgjuhler.villagertradeinfo.guide;

import io.github.mgjuhler.villagertradeinfo.VillagerTradeInfoClient;
import io.github.mgjuhler.villagertradeinfo.core.GuideMath;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** What the player sees while being led: what they are after, how far, and which way. */
public final class GuideHud {
	private static final int Y = 34;

	private GuideHud() {
	}

	/** "Mending · 23 m ↗ ↑", or null when nothing is shown. */
	public static String text(Minecraft mc) {
		if (!Guide.active() || !VillagerTradeInfoClient.config().hudArrow || mc.player == null) {
			return null;
		}
		if (Guide.elsewhere(mc)) {
			return Guide.label() + " · " + net.minecraft.network.chat.Component.translatable("villagertradeinfo.guide.elsewhere").getString();
		}
		double px = mc.player.getX();
		double pz = mc.player.getZ();
		long meters = Math.round(GuideMath.distance(px, pz, Guide.x(), Guide.z()));
		StringBuilder text = new StringBuilder(Guide.label()).append(" · ").append(meters).append(" m ")
				.append(GuideMath.ARROWS[GuideMath.arrow(px, pz, mc.player.getYRot(), Guide.x(), Guide.z())]);
		int vertical = GuideMath.vertical(mc.player.getY(), Guide.y());
		if (vertical != 0) {
			text.append(vertical > 0 ? " ▲" : " ▼");
		}
		return text.toString();
	}

	public static void extract(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.hideGui) {
			return;
		}
		String text = text(mc);
		if (text == null) {
			return;
		}
		Font font = mc.font;
		int width = font.width(text);
		int x = (g.guiWidth() - width) / 2;
		g.fill(x - 5, Y - 4, x + width + 5, Y + font.lineHeight + 3, 0xA0000000);
		g.text(font, text, x, Y, 0xFFFFFFFF);
	}
}
