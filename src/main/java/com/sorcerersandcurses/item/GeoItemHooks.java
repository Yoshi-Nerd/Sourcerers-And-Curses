package com.sorcerersandcurses.item;

import java.util.function.Function;
import net.minecraft.world.item.Item;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;

/**
 * Ponte servidor/cliente dos itens GeckoLib: o item (código comum) não pode citar os renderers (só cliente),
 * então o cliente registra aqui a fábrica no {@code onInitializeClient}. O GeckoLib só pede o provider na
 * primeira renderização (memoizado), sempre depois da inicialização do cliente; no servidor nunca é chamado.
 */
public final class GeoItemHooks {
	private static volatile Function<Item, GeoRenderProvider> factory;

	private GeoItemHooks() {}

	public static void setFactory(Function<Item, GeoRenderProvider> f) {
		factory = f;
	}

	static GeoRenderProvider provider(Item item) {
		Function<Item, GeoRenderProvider> f = factory;
		return f == null ? null : f.apply(item);
	}
}
