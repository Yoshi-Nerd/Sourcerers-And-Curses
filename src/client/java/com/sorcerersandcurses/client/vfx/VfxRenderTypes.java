package com.sorcerersandcurses.client.vfx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

/**
 * RenderTypes do VFX (padrão do projeto): {@link #ADDITIVE} para núcleo, aura e raios (mistura aditiva,
 * sem cull, sem escrever profundidade) e {@link #SOFT} para fumaça e tinta escura (alfa normal). Criados
 * uma vez; a classe estende RenderType só para alcançar os estados protegidos.
 */
public final class VfxRenderTypes extends RenderType {
	public static final RenderType ADDITIVE = create("sorcerers_vfx_additive", DefaultVertexFormat.POSITION_COLOR,
			VertexFormat.Mode.QUADS, 1 << 16, false, true, CompositeState.builder()
					.setShaderState(RENDERTYPE_LIGHTNING_SHADER)
					.setTransparencyState(LIGHTNING_TRANSPARENCY)
					.setCullState(NO_CULL)
					.setWriteMaskState(COLOR_WRITE)
					.createCompositeState(false));

	public static final RenderType SOFT = create("sorcerers_vfx_soft", DefaultVertexFormat.POSITION_COLOR,
			VertexFormat.Mode.QUADS, 1 << 14, false, true, CompositeState.builder()
					.setShaderState(RENDERTYPE_LIGHTNING_SHADER)
					.setTransparencyState(TRANSLUCENT_TRANSPARENCY)
					.setCullState(NO_CULL)
					.setWriteMaskState(COLOR_WRITE)
					.createCompositeState(false));

	private VfxRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling,
			boolean sort, Runnable setup, Runnable clear) {
		super(name, format, mode, size, crumbling, sort, setup, clear);
	}
}
